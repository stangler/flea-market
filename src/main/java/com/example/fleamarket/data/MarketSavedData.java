package com.example.fleamarket.data;

import com.example.fleamarket.market.MarketListing;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;

public class MarketSavedData extends SavedData {

    private static final Codec<Map<UUID, Long>> BALANCES_CODEC =
        Codec.unboundedMap(Codec.STRING.xmap(UUID::fromString, UUID::toString), Codec.LONG);

    private static final Codec<MarketSavedData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
        MarketListing.CODEC.listOf().fieldOf("listings").forGetter(data ->
            new ArrayList<>(data.listings.values())),
        BALANCES_CODEC.fieldOf("balances").forGetter(data -> data.balances),
        Codec.STRING.xmap(UUID::fromString, UUID::toString)
            .listOf().fieldOf("bonusReceived").forGetter(data ->
                new ArrayList<>(data.bonusReceived)),
        Codec.STRING.xmap(UUID::fromString, UUID::toString)
            .listOf().optionalFieldOf("bellGiven", List.of()).forGetter(data ->
                new ArrayList<>(data.bellGiven))
    ).apply(inst, MarketSavedData::fromParts));

    public static final SavedDataType<MarketSavedData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("fleamarket", "data"),
        MarketSavedData::new,
        CODEC,
        null
    );

    /** Codec デシリアライズ用 */
    private static MarketSavedData fromParts(List<MarketListing> listings,
                                             Map<UUID, Long> balances,
                                             List<UUID> bonusReceived,
                                             List<UUID> bellGiven) {
        MarketSavedData data = new MarketSavedData();
        for (MarketListing l : listings) {
            data.listings.put(l.getListingId(), l);
        }
        data.balances.putAll(balances);
        data.bonusReceived.addAll(bonusReceived);
        data.bellGiven.addAll(bellGiven);
        return data;
    }

    private final Map<UUID, MarketListing> listings = new LinkedHashMap<>();
    private final Map<UUID, Long> balances = new HashMap<>();
    private final Set<UUID> bonusReceived = new HashSet<>();

    /** おみせのベルを渡したプレイヤー（初回ボーナスとは別管理） */
    private final Set<UUID> bellGiven = new HashSet<>();

    public static MarketSavedData get(ServerLevel level) {
        return level.getServer()
            .overworld()
            .getDataStorage()
            .computeIfAbsent(TYPE);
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
        UUID mobUUID = UUID.nameUUIDFromBytes(listing.getSellerName().getBytes());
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
