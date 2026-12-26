package com.example.fleamarket.network.payload;

import net.minecraft.network.FriendlyByteBuf;

/** C→S: 出品リクエスト（手に持っているアイテム + 入力した価格） */
public record SellPayload(long price) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeLong(price);
    }

    public static SellPayload decode(FriendlyByteBuf buf) {
        return new SellPayload(buf.readLong());
    }
}
