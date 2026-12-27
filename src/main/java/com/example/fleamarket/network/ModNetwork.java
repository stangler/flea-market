package com.example.fleamarket.network;

import com.example.fleamarket.FleaMarketMod;
import com.example.fleamarket.client.ClientNetworkHandler;
import com.example.fleamarket.data.MarketSavedData;
import com.example.fleamarket.market.MarketListing;
import com.example.fleamarket.market.MobListingGenerator;
import com.example.fleamarket.market.SellRules;
import com.example.fleamarket.network.payload.*;
import com.example.fleamarket.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class ModNetwork {

    // ── エラー色定数 ─────────────────────────────────────
    public static final int COLOR_ERROR   = 0xFF4444; // 赤: 残高不足・取消不可など
    public static final int COLOR_WARN    = 0xFF8844; // 橙: バリデーション系
    public static final int COLOR_SUCCESS = 0x44FF88; // 緑（必要時）

    private static final String VERSION = "2";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(FleaMarketMod.MOD_ID, "main"),
        () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        int id = 0;

        // ── S→C ─────────────────────────────────────────
        CHANNEL.messageBuilder(OpenMarketPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(OpenMarketPayload::encode)
            .decoder(OpenMarketPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleOpenMarket()))
            .add();
        CHANNEL.messageBuilder(SyncListingsPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncListingsPayload::encode)
            .decoder(SyncListingsPayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleSyncListings(msg)))
            .add();
        CHANNEL.messageBuilder(ErrorMessagePayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ErrorMessagePayload::encode)
            .decoder(ErrorMessagePayload::decode)
            .consumerMainThread((msg, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientNetworkHandler.handleErrorMessage(msg)))
            .add();

        // ── C→S ─────────────────────────────────────────
        CHANNEL.messageBuilder(BuyPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(BuyPayload::encode)
            .decoder(BuyPayload::decode)
            .consumerMainThread(ModNetwork::handleBuy)
            .add();
        CHANNEL.messageBuilder(SellPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(SellPayload::encode)
            .decoder(SellPayload::decode)
            .consumerMainThread(ModNetwork::handleSell)
            .add();
        CHANNEL.messageBuilder(CancelListingPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(CancelListingPayload::encode)
            .decoder(CancelListingPayload::decode)
            .consumerMainThread(ModNetwork::handleCancelListing)
            .add();
        CHANNEL.messageBuilder(RequestOpenMarketPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(RequestOpenMarketPayload::encode)
            .decoder(RequestOpenMarketPayload::decode)
            .consumerMainThread(ModNetwork::handleRequestOpenMarket)
            .add();
    }

    // ── C→S ハンドラ ─────────────────────────────────────

    private static void handleRequestOpenMarket(RequestOpenMarketPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        com.example.fleamarket.command.MarketCommand.openMarket(sp);
    }

    private static void handleBuy(BuyPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        MarketSavedData data = MarketSavedData.get(sp.serverLevel());
        boolean ok = data.purchase(sp.getUUID(), sp.getName().getString(), payload.listingId());
        if (ok) {
            data.getListing(payload.listingId()).ifPresent(l ->
                sp.getInventory().placeItemBackInInventory(l.getItemStack()));
            sp.sendSystemMessage(I18n.tr("message.fleamarket.buy_success",
                I18n.amount(data.getBalance(sp.getUUID()))));
            MobListingGenerator.replenishMarketIfNeeded(data);
        } else {
            sendError(sp, "message.fleamarket.buy_failed", COLOR_ERROR);
        }
        syncListingsToPlayer(sp, data);
    }

    private static void handleSell(SellPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (payload.price() <= 0) {
            sendError(sp, "message.fleamarket.invalid_price", COLOR_WARN);
            return;
        }
        if (!SellRules.isSlotInRange(payload.slot())) {
            sendError(sp, "message.fleamarket.invalid_slot", COLOR_WARN);
            return;
        }

        MarketSavedData data = MarketSavedData.get(sp.serverLevel());

        // スロットの中身をサーバー側で読み直す（クライアント申告は信用しない）
        var inventory = sp.getInventory();
        ItemStack stack = inventory.getItem(payload.slot());
        if (stack.isEmpty()) {
            sendError(sp, "message.fleamarket.empty_slot", COLOR_WARN);
            return;
        }
        if (!SellRules.isSellable(stack)) {
            sendError(sp, "message.fleamarket.item_not_sellable", COLOR_WARN);
            return;
        }

        ItemStack sold = stack.copy();
        Component itemName = sold.getHoverName();

        data.addListing(new MarketListing(
            UUID.randomUUID(),
            sp.getName().getString(),
            sp.getUUID(),
            sold,
            payload.price()
        ));
        inventory.removeItem(payload.slot(), stack.getCount());
        sp.containerMenu.broadcastChanges();
        sp.sendSystemMessage(I18n.tr("message.fleamarket.sell_success",
            itemName, I18n.amount(payload.price())));
        syncListingsToPlayer(sp, data);
    }

    private static void handleCancelListing(CancelListingPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        MarketSavedData data = MarketSavedData.get(sp.serverLevel());

        var opt = data.getListing(payload.listingId());
        if (opt.isEmpty()) {
            sendError(sp, "message.fleamarket.listing_not_found", COLOR_WARN);
            return;
        }
        var listing = opt.get();

        // 本人確認（sellerId の UUID 一致）
        if (!listing.getSellerId().equals(sp.getUUID())) {
            sendError(sp, "message.fleamarket.cancel_own_only", COLOR_WARN);
            return;
        }

        Component itemName = listing.getItemStack().getHoverName();

        data.removeListing(payload.listingId());
        sp.getInventory().placeItemBackInInventory(listing.getItemStack());

        sp.sendSystemMessage(I18n.tr("message.fleamarket.cancel_success", itemName));
        syncListingsToPlayer(sp, data);
    }

    // ── ヘルパー ─────────────────────────────────────────

    public static void sendToPlayer(ServerPlayer sp, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    /**
     * GUI内エラーラベルをプレイヤーに送信（color は 0xRRGGBB）。
     * message は翻訳キー。Component JSON に変換して送り、クライアント言語で解決する。
     */
    public static void sendError(ServerPlayer sp, String translationKey, int color) {
        sendError(sp, translationKey, color, new Object[0]);
    }

    public static void sendError(ServerPlayer sp, String translationKey, int color, Object... args) {
        sendToPlayer(sp, new ErrorMessagePayload(
            I18n.toJson(I18n.tr(translationKey, args)), color));
    }

    /** デフォルト赤エラー */
    public static void sendError(ServerPlayer sp, String translationKey) {
        sendError(sp, translationKey, COLOR_ERROR, new Object[0]);
    }

    public static void syncListingsToPlayer(ServerPlayer sp, MarketSavedData data) {
        List<SyncListingsPayload.ListingDto> dtos = data.getActiveListings()
            .stream()
            .map(SyncListingsPayload.ListingDto::from)
            .toList();
        sendToPlayer(sp, new SyncListingsPayload(dtos, data.getBalance(sp.getUUID())));
    }
}
