package com.arcanelegacy.spell;

/** バーニング（視線先の mob の足元に火柱）の数値（MC 非依存）。 */
public final class BurningRules {
    /** ターゲットを探す最大距離（ブロック） */
    public static final double RANGE = 24.0;
    /** 火柱の当たり判定の半径・高さ（ブロック） */
    public static final double PILLAR_RADIUS = 1.5;
    public static final double PILLAR_HEIGHT = 3.5;
    /** 火柱が立った瞬間のダメージ */
    public static final float DAMAGE = 6.0F;
    /** 燃焼の秒数 */
    public static final int BURN_SECONDS = 6;
    /** 鈍足の時間（tick）とレベル（0 = I） */
    public static final int SLOW_TICKS = 100;
    public static final int SLOW_AMPLIFIER = 1;

    private BurningRules() {}
}
