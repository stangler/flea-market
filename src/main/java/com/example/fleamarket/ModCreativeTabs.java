package com.example.fleamarket;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 専用クリエイティブタブ「Flea Market」。
 * shop_bell / dollar_coin をここに並べる。
 */
public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FleaMarketMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FLEA_MARKET_TAB =
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.fleamarket"))
            .icon(() -> new ItemStack(ModItems.SHOP_BELL.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.SHOP_BELL.get());
                output.accept(ModItems.DOLLAR_COIN.get());
            })
            .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
