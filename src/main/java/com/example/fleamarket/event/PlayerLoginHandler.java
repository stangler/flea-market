package com.example.fleamarket.event;

import com.example.fleamarket.FleaMarketMod;
import com.example.fleamarket.data.MarketSavedData;
import com.example.fleamarket.util.I18n;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class PlayerLoginHandler {

    private static final long INITIAL_BONUS = 10_000L;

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
    }
}
