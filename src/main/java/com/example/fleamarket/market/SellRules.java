package com.example.fleamarket.market;

import com.example.fleamarket.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 出品可否の判定。クライアント（選択不可の見た目）とサーバー（検証）で同じルールを共有する。
 * スロット番号は Player のインベントリ番号:
 * 0-8 = ホットバー、9-35 = メインインベントリ。
 */
public final class SellRules {

    /** 出品に使えるスロット数（ホットバー9 + メイン27） */
    public static final int SELLABLE_SLOT_COUNT = 36;

    /** この2アイテムは出品不可 */
    private static boolean isForbidden(Item item) {
        return item == ModItems.SHOP_BELL.get() || item == ModItems.DOLLAR_COIN.get();
    }

    private SellRules() {}

    public static boolean isSlotInRange(int slot) {
        return slot >= 0 && slot < SELLABLE_SLOT_COUNT;
    }

    /** 空でなく、出品禁止アイテムでもないこと */
    public static boolean isSellable(ItemStack stack) {
        return !stack.isEmpty() && !isForbidden(stack.getItem());
    }
}
