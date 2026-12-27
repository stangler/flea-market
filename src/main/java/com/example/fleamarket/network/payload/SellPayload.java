package com.example.fleamarket.network.payload;

import net.minecraft.network.FriendlyByteBuf;

/**
 * C→S: 出品リクエスト（選んだインベントリスロット番号 + 入力した価格）。
 * アイテムの中身はサーバー側でスロットから読み直す（クライアントの申告は信用しない）。
 */
public record SellPayload(int slot, long price) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(slot);
        buf.writeLong(price);
    }

    public static SellPayload decode(FriendlyByteBuf buf) {
        return new SellPayload(buf.readVarInt(), buf.readLong());
    }
}
