package com.example.fleamarket.util;

import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;

/**
 * Component を翻訳キーのまま JSON で送受信するユーティリティ。
 * サーバー側で Component.translatable を作り JSON 化してクライアントへ送ると、
 * クライアントの言語設定で解決される（サーバー側は訳文を持たない）。
 */
public final class I18n {

    private I18n() {}

    public static String toJson(Component component) {
        return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, component)
            .result()
            .map(json -> json.toString())
            .orElse("");
    }

    public static Component fromJson(String json) {
        if (json == null || json.isEmpty()) return Component.empty();
        try {
            return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, com.google.gson.JsonParser.parseString(json))
                .result()
                .orElseGet(() -> Component.literal(json));
        } catch (Exception e) {
            return Component.literal(json);
        }
    }

    public static MutableComponent tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    /** $ 付き数値フォーマット（ロケール非依存） */
    public static String amount(long amount) {
        return String.format("%,d", amount);
    }
}
