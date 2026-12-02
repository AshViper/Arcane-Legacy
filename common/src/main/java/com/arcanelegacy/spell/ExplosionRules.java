package com.arcanelegacy.spell;

/** エクスプロージョン（核爆発のような超大型爆発）の数値（MC 非依存）。 */
public final class ExplosionRules {
    /** 狙える最大距離（ブロック）。視線の先のブロックまたは相手の位置が爆心になる */
    public static final double RANGE = 64.0;
    /** 爆風の半径（ブロック）。範囲内の生き物にダメージと吹き飛ばし */
    public static final double RADIUS = 20.0;
    /** 爆心でのダメージ（外縁で {@link #EDGE_FRACTION} 倍） */
    public static final float DAMAGE = 80.0F;
    public static final double EDGE_FRACTION = 0.15;
    /** 外へ吹き飛ばす水平の速さと、上向きの速さ（爆心ほど強い） */
    public static final double KNOCKBACK = 2.5;
    public static final double LIFT = 1.0;
    /** 巻き込まれた相手が燃える秒数 */
    public static final int BURN_SECONDS = 8;

    /** 地形に開けるクレーターの半径（ブロック）。mobGriefing が false のときは壊さない */
    public static final int CRATER_RADIUS = 8;
    /** クレーターは浅い鉢型（縦方向の距離をこの倍率にして測る） */
    public static final double CRATER_DEPTH_SCALE = 1.4;
    /** これ以上硬いブロック（黒曜石・岩盤など）は壊さない */
    public static final float MAX_BREAKABLE_HARDNESS = 30.0F;

    /** 演出を見せる最大距離（ブロック）。核爆発なので遠くからも見える */
    public static final double FX_DISTANCE = 256.0;

    private ExplosionRules() {}

    /** 爆心からの距離 dist（ブロック）でのダメージ。範囲外は 0 */
    public static float damageAt(double dist) {
        if (dist >= RADIUS) return 0F;
        double t = dist / RADIUS;
        return (float) (DAMAGE * (1.0 - (1.0 - EDGE_FRACTION) * t));
    }

    /** 爆心からの差 (dx, dy, dz) のブロックがクレーターに入るか */
    public static boolean inCrater(int dx, int dy, int dz) {
        double v = dy * CRATER_DEPTH_SCALE;
        return dx * dx + v * v + dz * dz <= (double) CRATER_RADIUS * CRATER_RADIUS;
    }
}
