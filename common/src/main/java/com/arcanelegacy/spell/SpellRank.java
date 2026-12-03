package com.arcanelegacy.spell;

/**
 * 巻物のランク（MC 非依存）。どのスペルにも全ランクがあり、高いほど強い：
 * ダメージ・回復量・効果の時間に {@link #power()} が掛かる。召喚は召喚獣の与えるダメージに掛かる。
 */
public enum SpellRank {
    COMMON(1.0F, 0xFFFFFF, null, 0),
    RARE(1.2F, 0x55AAFF, "minecraft:gold_ingot", 4),
    SUPER_RARE(1.4F, 0xD070FF, "minecraft:diamond", 4),
    LEGEND(1.7F, 0xFFAA00, "minecraft:nether_star", 1);

    /** 巻物の NBT のキー（値は ordinal。無ければコモン） */
    public static final String SCROLL_KEY = "Rank";
    /** 魔導書の NBT のキーの頭（後ろにスペル名） */
    public static final String BOOK_KEY_PREFIX = "Rank_";

    private final float power;
    private final int color;

    private final String material;
    private final int materialCount;

    SpellRank(float power, int color, String material, int materialCount) {
        this.power = power;
        this.color = color;
        this.material = material;
        this.materialCount = materialCount;
    }

    /** 1つ上のランク。最上位なら null */
    public SpellRank next() {
        return this == LEGEND ? null : values()[ordinal() + 1];
    }

    /** このランクへ強化するときに巻物と一緒に並べる素材（アイテム ID、コモンは null） */
    public String material() {
        return material;
    }

    public int materialCount() {
        return materialCount;
    }

    public float power() {
        return power;
    }

    /** ランクに応じて強くした値（ダメージ・回復量） */
    public float scale(float value) {
        return value * power;
    }

    /** ランクに応じて延ばした時間（tick） */
    public int scaleTicks(int ticks) {
        return Math.round(ticks * power);
    }

    /** 表示の色（0xRRGGBB） */
    public int color() {
        return color;
    }

    public String translationKey() {
        return "rank.arcanelegacy." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public static SpellRank byIndex(int index) {
        return values()[Math.max(0, Math.min(values().length - 1, index))];
    }
}
