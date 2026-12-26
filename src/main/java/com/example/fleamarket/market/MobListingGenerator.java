package com.example.fleamarket.market;

import com.example.fleamarket.FleaMarketMod;
import com.example.fleamarket.data.MarketSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = FleaMarketMod.MOD_ID)
public class MobListingGenerator {

    private static List<MobListing> getStarterListings() {
        return List.of(
            new MobListing("steve", new ItemStack(Items.DIAMOND, 3),    8000),
            new MobListing("alex", new ItemStack(Items.BOW),           1200),
            new MobListing("steve", new ItemStack(Items.OAK_LOG, 64),   500),
            new MobListing("alex", new ItemStack(Items.COOKED_BEEF, 16), 800)
        );
    }

    private static List<MobListing> getVillagerListings() {
        return List.of(
            new MobListing("villager_a", new ItemStack(Items.BREAD, 10),        200),
            new MobListing("villager_b", new ItemStack(Items.IRON_SWORD),      1500),
            new MobListing("villager_c", new ItemStack(Items.GOLDEN_APPLE),    3000),
            new MobListing("villager_d", new ItemStack(Items.ENCHANTING_TABLE), 5000)
        );
    }

    @SubscribeEvent
    public static void onWorldLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(ServerLevel.OVERWORLD)) return;

        MarketSavedData data = MarketSavedData.get(level);

        if (data.getActiveListings().isEmpty()) {
            List<MobListing> starter = getStarterListings();
            List<MobListing> villager = getVillagerListings();
            addListings(data, starter);
            addListings(data, villager);
            FleaMarketMod.LOGGER.info("FleaMarket: モブ初期出品 {}件登録",
                starter.size() + villager.size());
        }
    }

    /**
- アクティブなモブ出品が目標数を下回っていたら補充する。
- 購入処理後に呼ばれる。
     */
    public static void replenishMarketIfNeeded(MarketSavedData marketData) {
        List<MobListing> allMobListings = new ArrayList<>();
        allMobListings.addAll(getStarterListings());
        allMobListings.addAll(getVillagerListings());
        int targetCount = allMobListings.size();

        long activeMobCount = marketData.getActiveListings().stream()
            .filter(l -> MobConstants.mobUUID(l.getSellerName()).equals(l.getSellerId()))
            .count();

        int needed = targetCount - (int) activeMobCount;
        if (needed <= 0) return;

        List<MobListing> toAdd = allMobListings.subList(0, Math.min(needed, targetCount));
        addListings(marketData, toAdd);
        FleaMarketMod.LOGGER.info("FleaMarket: フリマ自動再出品 {}件補充 (アクティブ残: {})",
            toAdd.size(), activeMobCount);
    }

    private static void addListings(MarketSavedData data, List<MobListing> templates) {
        for (MobListing t : templates) {
            data.addListing(new MarketListing(
                UUID.randomUUID(), t.sellerName(), MobConstants.mobUUID(t.sellerName()),
                t.item(), t.price()));
        }
    }

    record MobListing(String sellerName, ItemStack item, long price) {}
}
