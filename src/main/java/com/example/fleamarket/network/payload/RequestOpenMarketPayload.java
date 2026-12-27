package com.example.fleamarket.network.payload;

import net.minecraft.network.FriendlyByteBuf;

/**
 * C→S: キー入力などでフリマ画面を開く要求。
 * サーバー側で /market open と同じ処理（OpenMarketPayload 送信 + 出品同期）を行う。
 */
public record RequestOpenMarketPayload() {

    public void encode(FriendlyByteBuf buf) {
    }

    public static RequestOpenMarketPayload decode(FriendlyByteBuf buf) {
        return new RequestOpenMarketPayload();
    }
}
