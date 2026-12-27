package com.example.fleamarket.client;

import com.example.fleamarket.FleaMarketMod;
import com.example.fleamarket.network.ModNetwork;
import com.example.fleamarket.network.payload.RequestOpenMarketPayload;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * クライアント側キー入力処理。
 * キー押下でサーバーへ開く要求を送る。クライアントだけで画面を開かない。
 */
@Mod.EventBusSubscriber(modid = FleaMarketMod.MOD_ID, value = Dist.CLIENT)
public final class ClientKeyHandler {

    private ClientKeyHandler() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // consumeClick はキューを減らすので、ゲーム画面外でも必ず消費しておく
        while (ModKeyBindings.OPEN_MARKET.consumeClick()) {
            if (mc.screen == null) {
                ModNetwork.sendToServer(new RequestOpenMarketPayload());
            }
        }
    }
}
