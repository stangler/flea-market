package com.example.fleamarket.network.payload;

import net.minecraft.network.FriendlyByteBuf;

/** S→C: フリマGUIを開く命令 */
public record OpenMarketPayload() {

    public void encode(FriendlyByteBuf buf) {
    }

    public static OpenMarketPayload decode(FriendlyByteBuf buf) {
        return new OpenMarketPayload();
    }
}
