package com.arcanelegacy.spell;

/** 裁きの光の演出と地形破壊の数値（MC 非依存）。形は fx/JudgmentMesh。 */
public final class JudgmentRules {
    /** 魔法陣が下から順に開く間隔、光線が落ち始める時刻、地面に届く時刻、消える時刻（tick） */
    public static final int CIRCLE_STEP = 5, BEAM_TICK = 34, IMPACT_TICK = 38, END_TICK = 90;
    /** 光線の半径（直径5ブロック） */
    public static final double BEAM_RADIUS = 2.5;
    /** 重なる魔法陣の高さ（下から）と半径 */
    public static final double[] HEIGHTS = {10, 15, 21, 28, 36};
    public static final float[] RADII = {2.4F, 3.4F, 4.6F, 3.8F, 5.6F};
    /** 光線が降ってくる高さ */
    public static final double TOP = 40.0;

    /** クレーターの半径と深さ */
    public static final int CRATER_RADIUS = 4, CRATER_DEPTH = 2;
    /** これ以上硬いブロックは壊さない */
    public static final float MAX_BREAKABLE_HARDNESS = 30.0F;

    /** 着弾点のブロックを原点にした浅い鉢型。dy は 0 が着弾面の下の段 */
    public static boolean inCrater(int dx, int dy, int dz) {
        if (dy < -CRATER_DEPTH || dy > 1) return false;
        double v = Math.min(0, dy) * (double) CRATER_RADIUS / (CRATER_DEPTH + 0.5);
        return dx * dx + v * v + dz * dz <= CRATER_RADIUS * CRATER_RADIUS;
    }

    private JudgmentRules() {}
}
