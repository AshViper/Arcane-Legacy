package com.arcanelegacy.spell;

/** 光魔法（光の槍・裁きの光・聖域・光の盾）の数値（MC 非依存）。 */
public final class LightRules {
    /** 光の槍: 視線の直線上を貫く */
    public static final double LANCE_RANGE = 24.0;
    public static final double LANCE_WIDTH = 0.6;
    public static final float LANCE_DAMAGE = 7.0F;
    public static final float LANCE_UNDEAD_DAMAGE = 12.0F;

    /** 裁きの光: 狙った地点へ光の柱（演出と地形破壊は JudgmentRules） */
    public static final double JUDGMENT_RANGE = 32.0;
    public static final double JUDGMENT_RADIUS = 5.0;
    public static final double JUDGMENT_HEIGHT = 12.0;
    public static final float JUDGMENT_DAMAGE = 14.0F;
    public static final float JUDGMENT_UNDEAD_DAMAGE = 22.0F;

    /** 聖域: 唱えた場所に残る陣 */
    public static final int SANCTUARY_TICKS = 160;
    public static final int SANCTUARY_INTERVAL = 20;
    public static final double SANCTUARY_RADIUS = 4.0;
    public static final float SANCTUARY_HEAL = 2.0F;
    public static final float SANCTUARY_UNDEAD_DAMAGE = 4.0F;
    /** 唱えた人の永続データのキー */
    public static final String SANCTUARY_UNTIL_KEY = "arcanelegacy.sanctuaryUntil";
    public static final String SANCTUARY_X_KEY = "arcanelegacy.sanctuaryX";
    public static final String SANCTUARY_Y_KEY = "arcanelegacy.sanctuaryY";
    public static final String SANCTUARY_Z_KEY = "arcanelegacy.sanctuaryZ";
    public static final String SANCTUARY_DIM_KEY = "arcanelegacy.sanctuaryDim";
    public static final String SANCTUARY_POWER_KEY = "arcanelegacy.sanctuaryPower";

    /** 光の盾: 衝撃吸収（amplifier 2 = ハート6個分） */
    public static final int SHIELD_TICKS = 600;
    public static final int SHIELD_AMPLIFIER = 2;
    public static final String SHIELD_UNTIL_KEY = "arcanelegacy.lightShieldUntil";

    private LightRules() {}
}
