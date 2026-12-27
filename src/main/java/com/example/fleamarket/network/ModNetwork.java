package com.example.fleamarket.network;

import com.example.fleamarket.data.MarketSavedData;
import com.example.fleamarket.market.MarketListing;
import com.example.fleamarket.market.MobListingGenerator;
import com.example.fleamarket.market.SellRules;
import com.example.fleamarket.network.payload.*;
import com.example.fleamarket.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;
import java.util.UUID;

public class ModNetwork {

    // ── エラー色定数 ─────────────────────────────────────
    public static final int COLOR_ERROR   = 0xFF4444; // 赤: 残高不足・取消不可など
    public static final int COLOR_WARN    = 0xFF8844; // 橙: バリデーション系
    public static final int COLOR_SUCCESS = 0x44FF88; // 緑（必要時）

    public static void register(IEventBus modBus) {
        modBus.addListener(ModNetwork::onRegisterPayloads);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar reg = event.registrar("1");

        // ── S→C ─────────────────────────────────────────
        reg.playToClient(
            OpenMarketPayload.TYPE,
            OpenMarketPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() ->
                com.example.fleamarket.client.ClientNetworkHandler.handleOpenMarket()
            )
        );

        reg.playToClient(
            SyncListingsPayload.TYPE,
            SyncListingsPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() ->
                com.example.fleamarket.client.ClientNetworkHandler.handleSyncListings(payload)
            )
        );

        reg.playToClient(
            ErrorMessagePayload.TYPE,
            ErrorMessagePayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() ->
                com.example.fleamarket.client.ClientNetworkHandler.handleErrorMessage(payload)
            )
        );

        // ── C→S ─────────────────────────────────────────
        reg.playToServer(
            RequestOpenMarketPayload.TYPE,
            RequestOpenMarketPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer sp)) return;
                com.example.fleamarket.command.MarketCommand.openMarket(sp);
            })
        );

        reg.playToServer(
            BuyPayload.TYPE,
            BuyPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer sp)) return;
                MarketSavedData data = MarketSavedData.get(sp.level());
                boolean ok = data.purchase(sp.getUUID(), sp.getName().getString(), payload.listingId());
                if (ok) {
                    data.getListing(payload.listingId()).ifPresent(l ->
                        sp.getInventory().add(l.getItemStack()));
                    sp.sendSystemMessage(I18n.tr("message.fleamarket.buy_success",
                        I18n.amount(data.getBalance(sp.getUUID()))));
                    MobListingGenerator.replenishMarketIfNeeded(data);
                } else {
                    sendError(sp, "message.fleamarket.buy_failed", COLOR_ERROR);
                }
                syncListingsToPlayer(sp, data);
            })
        );

        reg.playToServer(
            SellPayload.TYPE,
            SellPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer sp)) return;

                if (payload.price() <= 0) {
                    sendError(sp, "message.fleamarket.invalid_price", COLOR_WARN);
                    return;
                }
                if (!SellRules.isSlotInRange(payload.slot())) {
                    sendError(sp, "message.fleamarket.invalid_slot", COLOR_WARN);
                    return;
                }

                MarketSavedData data = MarketSavedData.get(sp.level());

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
            })
        );

        reg.playToServer(
            CancelListingPayload.TYPE,
            CancelListingPayload.STREAM_CODEC,
            (payload, ctx) -> ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer sp)) return;
                MarketSavedData data = MarketSavedData.get(sp.level());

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
                sp.getInventory().add(listing.getItemStack());

                sp.sendSystemMessage(I18n.tr("message.fleamarket.cancel_success", itemName));
                syncListingsToPlayer(sp, data);
            })
        );
    }

    // ── ヘルパー ─────────────────────────────────────────

    /**
     * GUI内エラーラベルをプレイヤーに送信（color は 0xRRGGBB）。
     * translationKey は Component JSON に変換して送り、クライアント言語で解決する。
     */
    public static void sendError(ServerPlayer sp, String translationKey, int color) {
        PacketDistributor.sendToPlayer(sp,
            new ErrorMessagePayload(I18n.toJson(I18n.tr(translationKey)), color));
    }

    public static void sendError(ServerPlayer sp, String translationKey, int color, Object... args) {
        PacketDistributor.sendToPlayer(sp,
            new ErrorMessagePayload(I18n.toJson(I18n.tr(translationKey, args)), color));
    }

    /** デフォルト赤エラー */
    public static void sendError(ServerPlayer sp, String translationKey) {
        sendError(sp, translationKey, COLOR_ERROR);
    }

    public static void syncListingsToPlayer(ServerPlayer sp, MarketSavedData data) {
        List<SyncListingsPayload.ListingDto> dtos = data.getActiveListings()
            .stream()
            .map(SyncListingsPayload.ListingDto::from)
            .toList();
        PacketDistributor.sendToPlayer(sp,
            new SyncListingsPayload(dtos, data.getBalance(sp.getUUID())));
    }
}
