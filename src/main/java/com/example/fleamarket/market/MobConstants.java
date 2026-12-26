package com.example.fleamarket.market;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class MobConstants {

    private MobConstants() {}

    /**
     * 買い手としても動くモブ NPC の内部ID。
     * 内部IDは翻訳非依存の英字キー。表示名は translation key "mob.fleamarket." + id で解決する。
     */
    public static final String[] MOB_NAMES = {
        "villager_a", "villager_b", "villager_c", "villager_d", "villager_e",
        "wandering_trader", "witch", "vindicator", "pillager_2"
    };

    /** 出品専用のNPC（買い手としては動かない） */
    public static final String[] SELLER_ONLY_NAMES = { "steve", "alex" };

    private static final Set<String> MOB_NAME_SET =
        Arrays.stream(MOB_NAMES).collect(Collectors.toUnmodifiableSet());

    /** 出品者として現れ得る全NPC内部ID */
    private static final Set<String> MOB_ID_SET =
        Stream.concat(Arrays.stream(MOB_NAMES), Arrays.stream(SELLER_ONLY_NAMES))
            .collect(Collectors.toUnmodifiableSet());

    public static UUID mobUUID(String name) {
        return UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
    }

    /** 買い手モブか */
    public static boolean isMobName(String name) {
        return MOB_NAME_SET.contains(name);
    }

    /** NPC出品者か（表示名の翻訳対象） */
    public static boolean isMobId(String name) {
        return MOB_ID_SET.contains(name);
    }
}
