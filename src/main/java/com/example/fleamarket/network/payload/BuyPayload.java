package com.example.fleamarket.network.payload;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** C→S: 購入リクエスト */
public record BuyPayload(UUID listingId) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(listingId);
    }

    public static BuyPayload decode(FriendlyByteBuf buf) {
        return new BuyPayload(buf.readUUID());
    }
}
