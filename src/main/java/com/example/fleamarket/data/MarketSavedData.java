package com.example.fleamarket.data;

import com.example.fleamarket.market.MarketListing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class MarketSavedData extends SavedData {

    private static final String NAME = "fleamarket_data";

    private final Map<UUID, MarketListing> listings = new LinkedHashMap<>();
    private final Map<UUID, Long> balances = new HashMap<>();
    private final Set<UUID> bonusReceived = new HashSet<>();

    /** おみせのベルを渡したプレイヤー（初回ボーナスとは別管理） */
    private final Set<UUID> bellGiven = new HashSet<>();

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag listingList = new ListTag();
        for (MarketListing l : listings.values()) {
            listingList.add(l.save());
        }
        tag.put("listings", listingList);

        CompoundTag balanceTag = new CompoundTag();
        balances.forEach((id, amount) -> balanceTag.putLong(id.toString(), amount));
        tag.put("balances", balanceTag);

        ListTag bonusList = new ListTag();
        for (UUID id : bonusReceived) {
            bonusList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("bonusReceived", bonusList);

        ListTag bellList = new ListTag();
        for (UUID id : bellGiven) {
            bellList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("bellGiven", bellList);
        return tag;
    }

    private static MarketSavedData load(CompoundTag tag) {
        MarketSavedData data = new MarketSavedData();

        ListTag listingList = tag.getList("listings", Tag.TAG_COMPOUND);
        for (int i = 0; i < listingList.size(); i++) {
            MarketListing l = MarketListing.load(listingList.getCompound(i));
            data.listings.put(l.getListingId(), l);
        }

        CompoundTag balanceTag = tag.getCompound("balances");
        for (String key : balanceTag.getAllKeys()) {
            data.balances.put(UUID.fromString(key), balanceTag.getLong(key));
        }

        ListTag bonusList = tag.getList("bonusReceived", Tag.TAG_STRING);
        for (int i = 0; i < bonusList.size(); i++) {
            data.bonusReceived.add(UUID.fromString(bonusList.getString(i)));
        }

        // 旧バージョンのセーブには存在しない → 空扱い（既存プレイヤーにもベルが1回渡る）
        ListTag bellList = tag.getList("bellGiven", Tag.TAG_STRING);
        for (int i = 0; i < bellList.size(); i++) {
            data.bellGiven.add(UUID.fromString(bellList.getString(i)));
        }
        return data;
    }

    public static MarketSavedData get(ServerLevel level) {
        return level.getServer()
            .overworld()
            .getDataStorage()
            .computeIfAbsent(MarketSavedData::load, MarketSavedData::new, NAME);
    }

    // ===== 出品操作 =====

    public UUID addListing(MarketListing listing) {
        listings.put(listing.getListingId(), listing);
        setDirty();
        return listing.getListingId();
    }

    public Optional<MarketListing> getListing(UUID id) {
        return Optional.ofNullable(listings.get(id));
    }

    /** 出品取消（プレイヤー自身が取り消す場合に使用） */
    public void removeListing(UUID id) {
        listings.remove(id);
        setDirty();
    }

    public List<MarketListing> getActiveListings() {
        return listings.values().stream()
            .filter(l -> !l.isSold())
            .toList();
    }

    public boolean purchase(UUID buyerId, String buyerName, UUID listingId) {
        MarketListing listing = listings.get(listingId);
        if (listing == null || listing.isSold()) return false;

        long price = listing.getPrice();
        long buyerBalance = getBalance(buyerId);
        if (buyerBalance < price) return false;

        setBalance(buyerId, buyerBalance - price);
        long fee = isMobSeller(listing) ? 0L : calcFee(price);
        addBalance(listing.getSellerId(), price - fee);
        listing.markSold();
        setDirty();
        return true;
    }

    // ===== 手数料 =====

    /** 出品手数料：5%・最低$1（モブ出品者には適用しない） */
    public static long calcFee(long price) {
        return Math.max(1L, Math.round(price * 0.05));
    }

    private static boolean isMobSeller(MarketListing listing) {
        UUID mobUUID = UUID.nameUUIDFromBytes(
            listing.getSellerName().getBytes(StandardCharsets.UTF_8));
        return listing.getSellerId().equals(mobUUID);
    }

    // ===== 残高操作 =====

    public long getBalance(UUID playerId) {
        return balances.getOrDefault(playerId, 0L);
    }

    public void setBalance(UUID playerId, long amount) {
        balances.put(playerId, Math.max(0, amount));
        setDirty();
    }

    public void addBalance(UUID playerId, long amount) {
        setBalance(playerId, getBalance(playerId) + amount);
    }

    // ===== 初回ボーナス管理 =====

    public boolean hasReceivedBonus(UUID playerId) {
        return bonusReceived.contains(playerId);
    }

    public void markBonusReceived(UUID playerId) {
        bonusReceived.add(playerId);
        setDirty();
    }

    // ===== おみせのベル配布管理（初回ボーナスとは別フラグ） =====

    public boolean hasReceivedBell(UUID playerId) {
        return bellGiven.contains(playerId);
    }

    public void markBellGiven(UUID playerId) {
        bellGiven.add(playerId);
        setDirty();
    }
}
