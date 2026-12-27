package com.example.fleamarket.network.payload;

import com.example.fleamarket.FleaMarketMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * C→S: 出品リクエスト（選んだインベントリスロット番号 + 入力した価格）。
 * アイテムの中身はサーバー側でスロットから読み直す（クライアントの申告は信用しない）。
 */
public record SellPayload(int slot, long price) implements CustomPacketPayload {

    public static final Identifier ID_LOC =
        Identifier.fromNamespaceAndPath(FleaMarketMod.MOD_ID, "sell");

    public static final CustomPacketPayload.Type<SellPayload> TYPE =
        new CustomPacketPayload.Type<>(ID_LOC);

    public static final StreamCodec<FriendlyByteBuf, SellPayload> STREAM_CODEC =
        new StreamCodec<>() {
            @Override
            public SellPayload decode(FriendlyByteBuf buf) {
                return new SellPayload(buf.readVarInt(), buf.readLong());
            }

            @Override
            public void encode(FriendlyByteBuf buf, SellPayload payload) {
                buf.writeVarInt(payload.slot());
                buf.writeLong(payload.price());
            }
        };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
