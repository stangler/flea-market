package com.example.fleamarket;

import com.example.fleamarket.market.FleaMarketMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {

    public static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(ForgeRegistries.MENU_TYPES, FleaMarketMod.MOD_ID);

    public static final RegistryObject<MenuType<FleaMarketMenu>> FLEA_MARKET =
        MENUS.register("flea_market",
            () -> IForgeMenuType.create(FleaMarketMenu::new));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
    }
}
