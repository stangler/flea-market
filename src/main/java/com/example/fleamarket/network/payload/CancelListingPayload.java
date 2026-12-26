package com.example.fleamarket.network.payload;

import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

/** C→S: フリマ出品取消リクエスト */
public record CancelListingPayload(UUID listingId) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(listingId);
    }

    public static CancelListingPayload decode(FriendlyByteBuf buf) {
        return new CancelListingPayload(buf.readUUID());
    }
}
