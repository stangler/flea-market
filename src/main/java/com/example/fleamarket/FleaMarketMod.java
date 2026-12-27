package com.example.fleamarket;

import com.example.fleamarket.command.MarketCommand;
import com.example.fleamarket.event.PlayerLoginHandler;
import com.example.fleamarket.market.MobBuyerScheduler;
import com.example.fleamarket.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(FleaMarketMod.MOD_ID)
public class FleaMarketMod {

    public static final String MOD_ID = "fleamarket";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FleaMarketMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModNetwork.register();

        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.register(new PlayerLoginHandler());
        MinecraftForge.EVENT_BUS.register(new MobBuyerScheduler());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        MarketCommand.register(event.getDispatcher());
        LOGGER.info("FleaMarket: /market コマンド登録");
    }
}
