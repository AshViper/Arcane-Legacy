package com.arcanelegacy.spell;

/** 風のスペルの数値（MC 非依存）。 */
public final class WindRules {
    /** ゲイル: 射程・範囲・ダメージ・吹き飛ばし */
    public static final double GALE_RANGE = 24.0;
    public static final double GALE_RADIUS = 3.0;
    public static final float GALE_DAMAGE = 4.0F;
    public static final double GALE_PUSH = 1.4;
    public static final double GALE_LIFT = 0.5;

    /** テイルウィンド: 移動速度上昇・跳躍力上昇・落下速度低下 */
    public static final int TAILWIND_TICKS = 600;
    public static final int TAILWIND_SPEED_AMPLIFIER = 1;
    public static final int TAILWIND_JUMP_AMPLIFIER = 1;

    private WindRules() {}
}
