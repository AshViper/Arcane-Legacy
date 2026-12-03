package com.arcanelegacy.shadow;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 合成で受け継ぐ能力（Minecraft を参照しない部分）。
 *
 * <p>素材にした影は、その魔物らしい能力を 1 つ（{@link #forType} か {@link #infer}）と、素材が受け継いでいた能力を
 * ベースの影に渡す。同じ能力が重なると段階が上がる（{@link #MAX_LEVEL} まで）。能力の数に上限は無い。
 */
public final class ShadowTraits {

    /** 1 つの能力の段階の上限 */
    public static final int MAX_LEVEL = 3;

    public enum Trait {
        /** 矢を撃つ（スケルトンなど） */
        ARCHER("archer"),
        /** 火の玉を撃つ（ブレイズ・ガスト） */
        FIREBALL("fireball"),
        /** 近くの敵ごと吹き飛ばす（クリーパー） */
        BLAST("blast"),
        /** 当てた相手を燃やす（火に強い魔物） */
        FLAME("flame"),
        /** 当てた相手に毒（洞窟グモ・ハチ・ウィッチ） */
        VENOM("venom"),
        /** 当てた相手に衰弱（ウィザースケルトン・ウィザー） */
        WITHER("wither"),
        /** 当てた相手を遅くする（ストレイ） */
        FROST("frost"),
        /** 与えた傷の一部で回復する（ヴェックス・エヴォーカー） */
        LEECH("leech"),
        /** 離れた敵の後ろへ跳ぶ（エンダーマン・シュルカー） */
        BLINK("blink"),
        /** 体力が増える（ゾンビ・スライム・大きな魔物） */
        TOUGH("tough"),
        /** 攻撃力が増える（ヴィンディケーター・ラヴェジャー・ゴーレム） */
        FURY("fury"),
        /** 足が速くなる（クモ・ファントム） */
        SWIFT("swift");

        private final String id;

        Trait(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public String translationKey() {
            return "arcanelegacy.shadow.trait." + id;
        }

        public static Trait parse(String id) {
            for (Trait t : values()) {
                if (t.id.equals(id)) {
                    return t;
                }
            }
            return null;
        }
    }

    private static final Map<String, Trait> VANILLA = new LinkedHashMap<>();

    static {
        put(Trait.ARCHER, "skeleton", "bogged", "pillager", "piglin", "illusioner");
        put(Trait.FROST, "stray", "polar_bear", "snow_golem");
        put(Trait.FIREBALL, "blaze", "ghast", "breeze");
        put(Trait.BLAST, "creeper");
        put(Trait.FLAME, "magma_cube", "strider", "zoglin", "hoglin");
        put(Trait.VENOM, "cave_spider", "bee", "witch", "pufferfish");
        put(Trait.WITHER, "wither_skeleton", "wither");
        put(Trait.LEECH, "vex", "evoker", "drowned", "phantom");
        put(Trait.BLINK, "enderman", "endermite", "shulker", "ender_dragon");
        put(Trait.TOUGH, "zombie", "husk", "zombie_villager", "slime", "guardian", "elder_guardian", "turtle");
        put(Trait.FURY, "vindicator", "ravager", "iron_golem", "warden", "piglin_brute", "zombified_piglin");
        put(Trait.SWIFT, "spider", "silverfish", "wolf", "fox", "ocelot", "cat");
    }

    private static void put(Trait t, String... paths) {
        for (String p : paths) {
            VANILLA.put("minecraft:" + p, t);
        }
    }

    private ShadowTraits() {
    }

    /** バニラの魔物なら決まった能力、知らない魔物なら null（{@link #infer} で決める） */
    public static Trait forType(String typeId) {
        return VANILLA.get(typeId);
    }

    /** 他の MOD の魔物の能力を、遠くから撃つか・火に強いか・強さから決める */
    public static Trait infer(boolean ranged, boolean fireImmune, double maxHealth, double attack, double speed) {
        if (ranged) {
            return Trait.ARCHER;
        }
        if (fireImmune) {
            return Trait.FLAME;
        }
        if (maxHealth >= 60) {
            return Trait.TOUGH;
        }
        if (speed >= 0.32) {
            return Trait.SWIFT;
        }
        return Trait.FURY;
    }

    /** into に from の能力を足す（同じ能力は段階が上がる、上限 {@link #MAX_LEVEL}） */
    public static void merge(Map<String, Integer> into, Map<String, Integer> from) {
        from.forEach((k, v) -> add(into, k, v));
    }

    public static void add(Map<String, Integer> into, String trait, int level) {
        if (Trait.parse(trait) == null || level <= 0) {
            return;
        }
        into.merge(trait, level, (a, b) -> Math.min(MAX_LEVEL, a + b));
        into.computeIfPresent(trait, (k, v) -> Math.min(MAX_LEVEL, v));
    }

    public static int level(Map<String, Integer> traits, Trait t) {
        return Math.max(0, Math.min(MAX_LEVEL, traits.getOrDefault(t.id(), 0)));
    }

    // ------------------------------------------------------------------ 数値（段階 L = 1〜3）

    /** 体力の倍率（TOUGH） */
    public static double healthMul(int tough) {
        return 1 + 0.2 * tough;
    }

    /** 攻撃力の倍率（FURY） */
    public static double damageMul(int fury) {
        return 1 + 0.15 * fury;
    }

    /** 足の速さの倍率（SWIFT） */
    public static double speedMul(int swift) {
        return 1 + 0.1 * swift;
    }

    /** 撃つ・跳ぶ能力の待ち時間（tick） */
    public static int cooldown(Trait t, int level) {
        int l = Math.max(1, level);
        return switch (t) {
            case ARCHER -> 50 - 10 * l;
            case FIREBALL -> 80 - 15 * l;
            case BLAST -> 120 - 20 * l;
            case BLINK -> 100 - 20 * l;
            default -> 40;
        };
    }

    /** 当てたときの効果の長さ（tick） */
    public static int effectTicks(int level) {
        return 60 * Math.max(1, level);
    }

    /** 吸う割合（LEECH） */
    public static double leech(int level) {
        return 0.1 * level;
    }

    /** 吹き飛ばしの半径と傷（BLAST） */
    public static double blastRadius(int level) {
        return 2.5 + 0.5 * level;
    }

    public static float blastDamage(int level) {
        return 4 + 3 * level;
    }
}
