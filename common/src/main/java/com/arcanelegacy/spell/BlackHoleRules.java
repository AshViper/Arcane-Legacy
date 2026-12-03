package com.arcanelegacy.spell;

/**
 * ブラックホールの大きさと物理（MC 非依存）。現実の性質をゲーム向けに縮めたもの:
 * 引力は距離の 2 乗に反比例、体を引き裂く潮汐力は 3 乗に反比例、近いほど時間が遅れ、
 * 最後はホーキング放射で蒸発して閃光とともに消える。長さはブロック、時間は tick。
 */
public final class BlackHoleRules {
    /** 黒い影（光が出てこられない見た目の球）の半径 */
    public static final double SHADOW = 2.4;
    /** 降着円盤の内縁（これより内側は安定して回れず落ちる）と外縁 */
    public static final double DISK_INNER = 3.6, DISK_OUTER = 12.0;
    /** 円盤の傾き（ラジアン） */
    public static final double TILT = 0.24;
    /** 両極のジェットの長さ */
    public static final double JET_LENGTH = 18.0;
    /** 狙った地点から中心までの高さ */
    public static final double HEIGHT = 7.0;

    /** 生まれて大きくなる時間と、蒸発して縮む時間 */
    public static final int FORM_TICKS = 20, COLLAPSE_TICKS = 24;

    /** 引力の強さ（加速度 = GM / 距離²）と上限 */
    private static final double GM = 4.5, MAX_PULL = 0.3;
    /** 引き込まれる向きに対する、回り込む向きの強さ */
    public static final double SWIRL = 0.35;
    /** この内側は事象の地平面の近く。速度が失われ、抜け出せない */
    public static final double CAPTURE = 4.2;
    /** 潮汐力のダメージが基準どおりになる距離 */
    private static final double TIDAL_REFERENCE = 7.5;

    /** 蒸発の閃光が届く半径、ダメージ、吹き飛ばす速さ */
    public static final double BURST_RADIUS = 12.0;
    public static final float BURST_DAMAGE = 12F;
    public static final double BURST_PUSH = 1.8;

    private BlackHoleRules() {}

    /** 距離 d での 1 tick の加速度 */
    public static double pull(double d) {
        return Math.min(MAX_PULL, GM / Math.max(0.01, d * d));
    }

    /** 潮汐力のダメージ倍率（距離の 3 乗に反比例。0.3〜2.5 倍） */
    public static float tidal(double d) {
        double k = TIDAL_REFERENCE / Math.max(0.1, d);
        return (float) Math.max(0.3, Math.min(2.5, k * k * k));
    }

    /** 時間の遅れを表す鈍足の強さ（近いほど強い） */
    public static int dilation(double d) {
        return d < CAPTURE ? 4 : d < 7.5 ? 2 : d < 12.5 ? 1 : 0;
    }

    /** 見た目と引力の大きさ 0〜1。生まれるときに膨らみ、蒸発で縮む */
    public static double scale(double age, int duration) {
        if (age < FORM_TICKS) {
            double t = Math.max(0, age / FORM_TICKS);
            return 1 - (1 - t) * (1 - t) * (1 - t);
        }
        double left = duration - age;
        if (left >= COLLAPSE_TICKS) return 1;
        double t = Math.max(0, left / COLLAPSE_TICKS);
        return t * t;
    }
}
