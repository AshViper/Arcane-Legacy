package com.arcanelegacy.spell;

/** ブラストの数値（MC 非依存）。 */
public final class BlastRules {
    /** ターゲットを探す最大距離（ブロック） */
    public static final double RANGE = 24.0;
    /** 爆発の半径（ブロック） */
    public static final double RADIUS = 3.5;
    /** 中心でのダメージ（外縁ほど弱くなり、外縁で 40%） */
    public static final float DAMAGE = 9.0F;
    /** 中心から外へ吹き飛ばす水平の速さと、上向きの速さ */
    public static final double KNOCKBACK = 0.9;
    public static final double LIFT = 0.35;

    private BlastRules() {}

    /** 中心からの距離 dist（ブロック）でのダメージ。範囲外は 0 */
    public static float damageAt(double dist) {
        if (dist >= RADIUS) return 0F;
        return (float) (DAMAGE * (1.0 - 0.6 * dist / RADIUS));
    }
}
