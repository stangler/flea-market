package com.example.fleamarket;

import com.example.fleamarket.command.MarketCommand;
import com.example.fleamarket.event.PlayerLoginHandler;
import com.example.fleamarket.market.MobBuyerScheduler;
import com.example.fleamarket.network.ModNetwork;
import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(FleaMarketMod.MOD_ID)
public class FleaMarketMod {

    public static final String MOD_ID = "fleamarket";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FleaMarketMod(IEventBus modEventBus) {
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModNetwork.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.register(new PlayerLoginHandler());
        NeoForge.EVENT_BUS.register(new MobBuyerScheduler());

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            com.example.fleamarket.client.FleaMarketClient.init(modEventBus);
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("FleaMarket: common setup");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        MarketCommand.register(event.getDispatcher());
        LOGGER.info("FleaMarket: /market コマンド登録");
    }
}
