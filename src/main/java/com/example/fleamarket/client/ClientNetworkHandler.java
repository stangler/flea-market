package com.example.fleamarket.client;

import com.example.fleamarket.network.payload.ErrorMessagePayload;
import com.example.fleamarket.network.payload.SyncListingsPayload;
import net.minecraft.client.Minecraft;

/**
 * クライアント専用パケットハンドラ
 * サーバー側クラスから直接Minecraft.getInstanceを呼ばないための分離
 */
public class ClientNetworkHandler {

    // ── フリマ ───────────────────────────────────────────

    public static void handleOpenMarket() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new FleaMarketScreen());
    }

    public static void handleSyncListings(SyncListingsPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FleaMarketScreen screen) {
            screen.updateListings(payload.listings(), payload.balance());
        }
    }

    // ── GUI エラーラベル ──────────────────────────────────

    /**
     * S→C エラーメッセージ受信。
     * message は Component JSON。クライアント言語で解決して表示する。
     */
    public static void handleErrorMessage(ErrorMessagePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof FleaMarketScreen screen) {
            screen.showStatus(
                com.example.fleamarket.util.I18n.fromJson(payload.message()).getString(),
                payload.color());
        }
    }
}
