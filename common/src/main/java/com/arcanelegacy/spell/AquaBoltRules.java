package com.arcanelegacy.spell;

/** アクアボルト（水弾）の数値（MC 非依存）。 */
public final class AquaBoltRules {
    /** 命中時のダメージ */
    public static final float DAMAGE = 5.0F;
    /** 火に強い相手（ブレイズなど炎上しない mob）へのダメージ倍率 */
    public static final float FIRE_IMMUNE_MULTIPLIER = 2.0F;
    /** ノックバックの強さ */
    public static final double KNOCKBACK = 0.6;
    /** 着弾点のまわりの火を消す半径（ブロック） */
    public static final int EXTINGUISH_RADIUS = 1;

    private AquaBoltRules() {}
}
