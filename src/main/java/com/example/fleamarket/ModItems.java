package com.example.fleamarket;

import com.example.fleamarket.item.ShopBellItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(ForgeRegistries.ITEMS, FleaMarketMod.MOD_ID);

    /**
     * ドルコイン: ゲーム内通貨
     * スタック64枚。実際の残高はSavedDataで管理し、
     * このアイテムは「両替窓口」や「可視化」用途。
     */
    public static final RegistryObject<Item> DOLLAR_COIN =
        ITEMS.register("dollar_coin", () -> new Item(new Item.Properties().stacksTo(64)));

    /**
     * おみせのベル: 右クリックでフリーマーケット画面を開く入場アイテム。
     * スタック不可・右クリックで消費しない。
     */
    public static final RegistryObject<Item> SHOP_BELL =
        ITEMS.register("shop_bell", () -> new ShopBellItem(new Item.Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
