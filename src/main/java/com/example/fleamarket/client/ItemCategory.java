package com.example.fleamarket.client;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;

/**
 * アイテムカテゴリ 動的判定。保存データ変更なし。
 * キーは翻訳非依存。表示名は "fleamarket.category." + key。
 */
public final class ItemCategory {

    public static final String ALL = "all";

    /** 表示順（先頭は常に ALL） */
    public static final String[] KEYS = { "all", "weapon", "armor", "tool", "food", "block", "other" };

    private ItemCategory() {}

    public static String translationKey(String key) {
        return "fleamarket.category." + key;
    }

    public static String get(ItemStack stack) {
        if (stack.isEmpty()) return "other";
        Item item = stack.getItem();

        // 武器: 弓・クロスボウ・トライデント
        if (item instanceof BowItem
                || item instanceof CrossbowItem
                || item instanceof TridentItem) return "weapon";

        // 武器: 剣（アイテムIDで判定）
        if (stack.has(DataComponents.DAMAGE) || stack.has(DataComponents.MAX_DAMAGE)) {
            String id = item.toString();
            if (id.contains("sword")) return "weapon";
        }

        // 防具: 盾・装備スロットがあるもの
        if (item instanceof ShieldItem) return "armor";
        if (stack.has(DataComponents.EQUIPPABLE)) {
            var eq = stack.get(DataComponents.EQUIPPABLE);
            if (eq != null && eq.slot() != null) {
                var slot = eq.slot();
                if (slot != null && (slot.name().contains("HEAD") || slot.name().contains("CHEST")
                        || slot.name().contains("LEGS") || slot.name().contains("FEET"))) {
                    return "armor";
                }
            }
        }

        // 道具: ツルハシ・シャベル・斧・クワ
        if (item instanceof HoeItem) return "tool";
        String itemName = item.toString().toLowerCase();
        if (itemName.contains("pickaxe") || itemName.contains("shovel")
                || itemName.contains("axe") || itemName.contains("hoe")) return "tool";

        // 食料
        if (stack.has(DataComponents.FOOD)) return "food";

        // ブロック
        if (item instanceof BlockItem) return "block";

        return "other";
    }
}
