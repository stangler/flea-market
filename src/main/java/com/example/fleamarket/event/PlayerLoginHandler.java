package com.example.fleamarket.event;

import com.example.fleamarket.FleaMarketMod;
import com.example.fleamarket.ModItems;
import com.example.fleamarket.data.MarketSavedData;
import com.example.fleamarket.util.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class PlayerLoginHandler {

    private static final long INITIAL_BONUS = 1_000L;

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        MarketSavedData data = MarketSavedData.get(sp.serverLevel());

        // 初回のみボーナス付与
        if (!data.hasReceivedBonus(sp.getUUID())) {
            data.markBonusReceived(sp.getUUID());
            data.addBalance(sp.getUUID(), INITIAL_BONUS);
            sp.sendSystemMessage(I18n.tr("message.fleamarket.welcome", I18n.amount(INITIAL_BONUS)));
            FleaMarketMod.LOGGER.info("[FleaMarket] 初回ボーナス付与: {}", sp.getName().getString());
        }

        // おみせのベル初回配布（ボーナスとは別フラグで管理。既存ワールドのプレイヤーにも1回だけ渡る）
        if (!data.hasReceivedBell(sp.getUUID())) {
            data.markBellGiven(sp.getUUID());
            ItemStack bell = new ItemStack(ModItems.SHOP_BELL.get());
            if (!sp.getInventory().add(bell)) {
                ItemEntity drop = new ItemEntity(sp.level(), sp.getX(), sp.getY(), sp.getZ(), bell);
                drop.setPickUpDelay(0);
                sp.level().addFreshEntity(drop);
            }
            sp.sendSystemMessage(I18n.tr("message.fleamarket.bell_given",
                Component.keybind("key.fleamarket.open_market")));
            FleaMarketMod.LOGGER.info("[FleaMarket] おみせのベル配布: {}", sp.getName().getString());
        }
    }
}
