package com.example.fleamarket.network.payload;

import com.example.fleamarket.FleaMarketMod;
import com.example.fleamarket.market.MarketListing;
import com.example.fleamarket.util.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** S→C: フリマ出品一覧の同期 */
public record SyncListingsPayload(
    List<ListingDto> listings,
    long balance
) implements CustomPacketPayload {

    public static final Identifier ID_LOC =
        Identifier.fromNamespaceAndPath(FleaMarketMod.MOD_ID, "sync_listings");

    public static final CustomPacketPayload.Type<SyncListingsPayload> TYPE =
        new CustomPacketPayload.Type<>(ID_LOC);

    public static final StreamCodec<FriendlyByteBuf, SyncListingsPayload> STREAM_CODEC =
        new StreamCodec<>() {
            @Override
            public SyncListingsPayload decode(FriendlyByteBuf buf) {
                int size = buf.readVarInt();
                List<ListingDto> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) list.add(ListingDto.decode(buf));
                long balance = buf.readLong();
                return new SyncListingsPayload(list, balance);
            }

            @Override
            public void encode(FriendlyByteBuf buf, SyncListingsPayload payload) {
                buf.writeVarInt(payload.listings().size());
                for (ListingDto dto : payload.listings()) dto.encode(buf);
                buf.writeLong(payload.balance());
            }
        };

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

    /**
     * sellerId は UUID 一致でクライアント側の「自分の出品」判定に使う。
     * sellerName / itemName は Component の JSON 文字列で送り、クライアントの言語で表示する。
     */
    public record ListingDto(UUID listingId, UUID sellerId, String sellerName,
                             String itemName, int itemCount, long price, String itemId) {

        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(listingId);
            buf.writeUUID(sellerId);
            buf.writeUtf(sellerName);
            buf.writeUtf(itemName);
            buf.writeVarInt(itemCount);
            buf.writeLong(price);
            buf.writeUtf(itemId);
        }

        public static ListingDto decode(FriendlyByteBuf buf) {
            return new ListingDto(
                buf.readUUID(), buf.readUUID(), buf.readUtf(), buf.readUtf(),
                buf.readVarInt(), buf.readLong(), buf.readUtf());
        }

        public static ListingDto from(MarketListing listing) {
            String itemId = BuiltInRegistries.ITEM
                .getKey(listing.getItemStack().getItem()).toString();
            return new ListingDto(
                listing.getListingId(),
                listing.getSellerId(),
                I18n.toJson(listing.getSellerDisplayName()),
                I18n.toJson(listing.getItemStack().getHoverName()),
                listing.getItemStack().getCount(),
                listing.getPrice(),
                itemId);
        }

        /** クライアント側で JSON → Component */
        public Component sellerNameComponent() {
            return I18n.fromJson(sellerName);
        }

        public Component itemNameComponent() {
            return I18n.fromJson(itemName);
        }
    }
}
