package com.example.fleamarket;

import com.example.fleamarket.item.ShopBellItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister.Items ITEMS =
        DeferredRegister.createItems(FleaMarketMod.MOD_ID);

    /**
     * ドルコイン: ゲーム内通貨
     * スタック64枚。実際の残高はSavedDataで管理し、
     * このアイテムは「両替窓口」や「可視化」用途。
     */
    public static final DeferredItem<Item> DOLLAR_COIN =
        ITEMS.registerItem("dollar_coin", props -> new Item(
            props.stacksTo(64)
        ));

    /**
     * おみせのベル: 右クリックでフリーマーケット画面を開く入場アイテム。
     * スタック不可・右クリックで消費しない。
     */
    public static final DeferredItem<Item> SHOP_BELL =
        ITEMS.registerItem("shop_bell", props -> new ShopBellItem(
            props.stacksTo(1)
        ));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
