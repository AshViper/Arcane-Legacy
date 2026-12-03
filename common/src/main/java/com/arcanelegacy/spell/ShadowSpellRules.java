package com.arcanelegacy.spell;

/** 影の軍団の呪文の数値（MC 非依存）。Dungeon-Gates の呪文の段を、巻物のランクに割り当てる。 */
public final class ShadowSpellRules {
    /** 影の強さの倍率を持ち主に覚えさせるキー */
    public static final String POWER_KEY = "arcanelegacy.shadowPower";

    private ShadowSpellRules() {}

    private static int level(SpellRank rank) {
        return new int[]{1, 2, 3, 5}[rank.ordinal()];
    }

    /** 影の抽出: 成功率の上乗せ */
    public static double extractBonus(SpellRank rank) {
        return (level(rank) - 1) * 0.05;
    }

    /** 影の強化: 続く秒数 */
    public static int empowerSeconds(SpellRank rank) {
        return Math.round((10 + level(rank) * 4) * rank.power());
    }

    /** 影の強化: 力の段（II 以上は守りも付く） */
    public static int empowerAmplifier(SpellRank rank) {
        return Math.min(2, (level(rank) - 1) / 2);
    }

    /** 影の強化: 癒す割合 */
    public static float empowerHeal(SpellRank rank) {
        return 0.15F + level(rank) * 0.05F;
    }
}
