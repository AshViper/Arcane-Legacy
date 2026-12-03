package com.arcanelegacy.spell;

/** メテオの数値（MC 非依存）。当たり判定は各ローダーの entity/MeteorEntity、形は fx/MeteorMesh。 */
public final class MeteorRules {
    /** 空の陣が開いてから隕石が現れるまで、着弾まで、着弾後の余韻（tick） */
    public static final int OPEN_TICKS = 14, IMPACT_TICK = 64, AFTER_TICKS = 70;
    /** 隕石が現れる高さと、術者の後ろ側へずらす距離、岩の半径 */
    public static final double HEIGHT = 40.0, SLANT = 22.0, ROCK = 3.0;
    /** 着弾後に燃え続ける地面の半径・ダメージ・間隔 */
    public static final double BURN_RADIUS = 6.0;
    public static final float BURN_DAMAGE = 2.0F;
    public static final int BURN_INTERVAL = 10;

    /** 落下の進み具合 0〜1（落ちるほど速い） */
    public static double fall(double age) {
        double t = Math.max(0, Math.min(1, (age - OPEN_TICKS) / (IMPACT_TICK - OPEN_TICKS)));
        return t * t * 0.7 + t * 0.3;
    }

    /** 着弾点を原点にした隕石の中心 {x, y, z}。yaw は術者の向き（度） */
    public static double[] position(double age, float yaw) {
        double left = 1 - fall(age), a = Math.toRadians(yaw);
        // 術者の向きは (-sin, cos)。その反対側の空から来る
        return new double[] {Math.sin(a) * SLANT * left, ROCK * 0.5 + HEIGHT * left, -Math.cos(a) * SLANT * left};
    }

    /** 中心ほど痛い（縁で半分） */
    public static float falloff(double distance, double radius) {
        return (float) (1 - 0.5 * Math.max(0, Math.min(1, distance / radius)));
    }

    private MeteorRules() {}
}
