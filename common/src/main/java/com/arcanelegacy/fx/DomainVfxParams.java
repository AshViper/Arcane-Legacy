package com.arcanelegacy.fx;

/** 領域の展開演出（{@link DomainVfx}）の調整値。時間は tick（20 = 1 秒）、長さはブロック。 */
public final class DomainVfxParams {
    // ---- 小さい魔法陣
    public static final int SMALL_COUNT = 16;
    /** 術者からの水平距離、地面からの高さ、半径（それぞれ最小と最大） */
    public static final double SMALL_DIST_MIN = 7.0, SMALL_DIST_MAX = 17.0;
    public static final double SMALL_HEIGHT_MIN = 2.5, SMALL_HEIGHT_MAX = 12.0;
    public static final double SMALL_SIZE_MIN = 1.5, SMALL_SIZE_MAX = 3.2;
    /** 内側へ向く姿勢からの傾き（度、±） */
    public static final float SMALL_TILT = 40F;
    /** 次の陣が点くまでの間隔と、1 枚が点ききる時間 */
    public static final int SMALL_INTERVAL = 5, SMALL_OPEN = 10;
    /** 回転速度（度/tick） */
    public static final float SMALL_SPIN = 1.2F;

    // ---- 頭上の巨大な魔法陣（最後の小陣が点いてから開く）
    public static final double GIANT_HEIGHT = 16.0, GIANT_SIZE = 20.0;
    public static final int GIANT_OPEN = 60;
    public static final float GIANT_SPIN = 0.35F;

    // ---- 終了（巨大な陣 → 小陣を後に点いた順に消す）
    public static final int GIANT_CLOSE = 30, SMALL_CLOSE_INTERVAL = 3, SMALL_CLOSE = 10;

    // ---- 漂う粒子
    public static final int MOTES = 220;
    public static final double MOTE_SIZE = 0.07;
    public static final float MOTE_ALPHA = 0.65F, CIRCLE_ALPHA = 0.85F;

    // ---- 粒子の色（RGB 0〜1、Element の順）。魔法陣の絵は属性ごとの textures/entity/magic_circle_*.png
    public static final float[][] MOTE_COLORS = {
            {1.0F, 0.50F, 0.15F}, {0.35F, 0.70F, 1.0F}, {1.0F, 0.92F, 0.35F}, {0.45F, 0.90F, 0.35F}, {1.0F, 0.96F, 0.75F},
            {0.65F, 0.30F, 1.0F}, {1.0F, 0.62F, 0.15F}, {0.60F, 0.95F, 0.85F}, {1.0F, 0.55F, 0.80F}, {0.45F, 0.52F, 1.0F}};

    /** デバッグコマンドで再生する長さ */
    public static final int DEBUG_TICKS = 400;

    private DomainVfxParams() {}
}
