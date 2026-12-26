package com.example.fleamarket.event;

import com.example.fleamarket.FleaMarketMod;
import com.example.fleamarket.data.MarketSavedData;
import com.example.fleamarket.util.I18n;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public class PlayerLoginHandler {

    private static final long INITIAL_BONUS = 1_000L;

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        MarketSavedData data = MarketSavedData.get(sp.level());

        // 初回のみボーナス付与
        if (!data.hasReceivedBonus(sp.getUUID())) {
            data.markBonusReceived(sp.getUUID());
            data.addBalance(sp.getUUID(), INITIAL_BONUS);
            sp.sendSystemMessage(I18n.tr("message.fleamarket.welcome", I18n.amount(INITIAL_BONUS)));
            FleaMarketMod.LOGGER.info("[FleaMarket] 初回ボーナス付与: {}", sp.getName().getString());
        }
    }
}
