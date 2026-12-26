package com.example.fleamarket.network.payload;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/**
- S→C: GUI 内エラーラベル表示用
- message : 表示文字列
- color   : ARGB（alpha なし 0xRRGGBB で渡し、画面側でフェード計算）
 */
public record ErrorMessagePayload(String message, int color) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(message);
        buf.writeInt(color);
    }

    public static ErrorMessagePayload decode(FriendlyByteBuf buf) {
        return new ErrorMessagePayload(buf.readUtf(), buf.readInt());
    }
}
