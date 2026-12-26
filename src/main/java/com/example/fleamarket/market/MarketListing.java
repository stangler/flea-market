package com.example.fleamarket.market;

import com.example.fleamarket.util.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class MarketListing {

    private final UUID listingId;
    private final String sellerName;
    private final UUID sellerId;
    private ItemStack itemStack;
    private long price;
    private boolean sold;

    public MarketListing(UUID listingId, String sellerName, UUID sellerId,
                         ItemStack itemStack, long price) {
        this.listingId = listingId;
        this.sellerName = sellerName;
        this.sellerId = sellerId;
        this.itemStack = itemStack.copy();
        this.price = price;
        this.sold = false;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("listingId", listingId.toString());
        t.putString("sellerName", sellerName);
        t.putString("sellerId", sellerId.toString());
        t.put("item", itemStack.save(new CompoundTag()));
        t.putLong("price", price);
        t.putBoolean("sold", sold);
        return t;
    }

    public static MarketListing load(CompoundTag t) {
        MarketListing listing = new MarketListing(
            UUID.fromString(t.getString("listingId")),
            t.getString("sellerName"),
            UUID.fromString(t.getString("sellerId")),
            ItemStack.of(t.getCompound("item")),
            t.getLong("price"));
        listing.sold = t.getBoolean("sold");
        return listing;
    }

    /**
     * 出品者表示名。
     * NPC出品（sellerName がNPC内部ID）→ 翻訳キーの Component（クライアント言語で解決）。
     * プレイヤー出品 → プレイヤー名の literal。
     */
    public Component getSellerDisplayName() {
        if (MobConstants.isMobId(sellerName)) {
            return I18n.tr("mob.fleamarket." + sellerName);
        }
        return Component.literal(sellerName);
    }

    public UUID getListingId()     { return listingId; }
    public String getSellerName()  { return sellerName; }
    public UUID getSellerId()      { return sellerId; }
    public ItemStack getItemStack(){ return itemStack.copy(); }
    public long getPrice()         { return price; }
    public boolean isSold()        { return sold; }
    public void markSold()         { this.sold = true; }
}
