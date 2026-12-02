package com.arcanelegacy.spell;

/** 雷・自然・光・闇のスペルの数値（MC 非依存）。 */
public final class ElementSpellRules {
    /** 対象指定スペル（サンダーボルト・シャドウバインド）の射程（ブロック） */
    public static final double TARGET_RANGE = 24.0;

    /** サンダーボルト */
    public static final float THUNDER_DAMAGE = 8.0F;
    public static final int THUNDER_SLOW_TICKS = 60;
    public static final int THUNDER_SLOW_AMPLIFIER = 2;

    /** リグロウス */
    public static final float REGROWTH_HEAL = 6.0F;
    public static final int REGROWTH_REGEN_TICKS = 200;
    public static final int REGROWTH_REGEN_AMPLIFIER = 1;

    /** レディアンス */
    public static final double RADIANCE_RADIUS = 8.0;
    public static final float RADIANCE_UNDEAD_DAMAGE = 10.0F;
    public static final float RADIANCE_DAMAGE = 3.0F;
    public static final int RADIANCE_GLOW_TICKS = 200;

    /** シャドウバインド */
    public static final float SHADOW_DAMAGE = 4.0F;
    public static final int SHADOW_WITHER_TICKS = 100;
    public static final int SHADOW_WITHER_AMPLIFIER = 1;
    public static final int SHADOW_BLIND_TICKS = 60;
    public static final int SHADOW_SLOW_TICKS = 60;
    public static final int SHADOW_SLOW_AMPLIFIER = 3;

    private ElementSpellRules() {}
}
