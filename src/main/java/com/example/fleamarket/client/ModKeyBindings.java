package com.example.fleamarket.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;

/**
 * キー割当。キー設定画面で変更できる。
 * 初期キー: [M] フリーマーケットを開く
 */
public final class ModKeyBindings {

    /** カテゴリ（key.category.fleamarket） */
    public static final String CATEGORY = "key.categories.fleamarket";

    /** フリーマーケット画面を開く（初期キー M） */
    public static final KeyMapping OPEN_MARKET = new KeyMapping(
        "key.fleamarket.open_market",
        KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        InputConstants.KEY_M,
        CATEGORY
    );

    private ModKeyBindings() {}
}
