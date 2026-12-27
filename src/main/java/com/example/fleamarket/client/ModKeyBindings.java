package com.example.fleamarket.client;

import com.example.fleamarket.FleaMarketMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/**
 * キー割当。キー設定画面で変更できる。
 * 初期キー: [M] フリーマーケットを開く
 */
public final class ModKeyBindings {

    public static final KeyMapping.Category CATEGORY =
        new KeyMapping.Category(Identifier.fromNamespaceAndPath(FleaMarketMod.MOD_ID, "category"));

    /** フリーマーケット画面を開く（初期キー M） */
    public static final KeyMapping OPEN_MARKET = new KeyMapping(
        "key.fleamarket.open_market",
        InputConstants.KEY_M,
        CATEGORY
    );

    private ModKeyBindings() {}

    public static void registerAll(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_MARKET);
    }
}
