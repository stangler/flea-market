package com.example.fleamarket.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * クライアント専用の登録入口。
 * FleaMarketMod から Dist.CLIENT のときだけ呼ばれる。
 */
public final class FleaMarketClient {

    private FleaMarketClient() {}

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(FleaMarketClient::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(ClientKeyHandler::onKeyInput);
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        ModKeyBindings.registerAll(event);
    }
}
