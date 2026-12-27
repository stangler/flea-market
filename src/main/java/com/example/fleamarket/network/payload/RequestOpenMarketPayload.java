package com.example.fleamarket.network.payload;

import com.example.fleamarket.FleaMarketMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * C→S: キー入力などでフリマ画面を開く要求。
 * サーバー側で /market open と同じ処理（OpenMarketPayload 送信 + 出品同期）を行う。
 */
public record RequestOpenMarketPayload() implements CustomPacketPayload {

    public static final Identifier ID_LOC =
        Identifier.fromNamespaceAndPath(FleaMarketMod.MOD_ID, "request_open_market");

    public static final CustomPacketPayload.Type<RequestOpenMarketPayload> TYPE =
        new CustomPacketPayload.Type<>(ID_LOC);

    public static final StreamCodec<FriendlyByteBuf, RequestOpenMarketPayload> STREAM_CODEC =
        StreamCodec.unit(new RequestOpenMarketPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
