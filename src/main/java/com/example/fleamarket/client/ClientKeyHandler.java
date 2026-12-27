package com.example.fleamarket.client;

import com.example.fleamarket.network.payload.RequestOpenMarketPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * クライアント側キー入力処理。
 * キー押下でサーバーへ開く要求を送る。クライアントだけで画面を開かない。
 */
public final class ClientKeyHandler {

    private ClientKeyHandler() {}

    public static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // consumeClick はキューを減らすので、ゲーム画面外でも必ず消費しておく
        while (ModKeyBindings.OPEN_MARKET.consumeClick()) {
            if (mc.screen == null) {
                ClientPacketDistributor.sendToServer(new RequestOpenMarketPayload());
            }
        }
    }
}
