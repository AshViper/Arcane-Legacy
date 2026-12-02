package com.arcanelegacy.spell;

/** ガイザー（視線先の mob の足元に間欠泉）の数値（MC 非依存）。 */
public final class GeyserRules {
    /** ターゲットを探す最大距離（ブロック） */
    public static final double RANGE = 24.0;
    /** 水柱の当たり判定の半径・高さ（ブロック） */
    public static final double PILLAR_RADIUS = 1.5;
    public static final double PILLAR_HEIGHT = 4.0;
    /** 水柱が立った瞬間のダメージ */
    public static final float DAMAGE = 5.0F;
    /** 打ち上げる上向きの速度（約 3 ブロック） */
    public static final double LAUNCH_SPEED = 0.9;
    /** 鈍足の時間（tick）とレベル（0 = I） */
    public static final int SLOW_TICKS = 100;
    public static final int SLOW_AMPLIFIER = 1;

    private GeyserRules() {}
}
