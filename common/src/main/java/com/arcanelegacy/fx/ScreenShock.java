package com.arcanelegacy.fx;

/**
 * 大爆発を見たときの画面の閃光と揺れ（クライアント側の状態、MC 非依存）。
 * 大きな爆発の芯の粒子が生まれたときに {@link #trigger} する。距離は爆心とカメラの間。
 */
public final class ScreenShock {
    /** これより遠いと閃光も揺れも起きない（ブロック） */
    private static final double MAX_DISTANCE = 160.0;
    private static long startMillis;
    private static double ox, oy, oz;

    private ScreenShock() {}

    public static void trigger(double x, double y, double z) {
        startMillis = System.currentTimeMillis();
        ox = x;
        oy = y;
        oz = z;
    }

    private static double age() {
        return (System.currentTimeMillis() - startMillis) / 1000.0;
    }

    private static double strength(double cx, double cy, double cz) {
        double d = Math.sqrt((cx - ox) * (cx - ox) + (cy - oy) * (cy - oy) + (cz - oz) * (cz - oz));
        return Math.max(0, Math.min(1, 1.3 * (1 - d / MAX_DISTANCE)));
    }

    /** 画面にかぶせる色（ARGB）。かぶせないときは 0 */
    public static int flashColor(double cx, double cy, double cz) {
        double a = age();
        if (a > 1.6) return 0;
        double fade = a < 0.12 ? 1 : 1 - (a - 0.12) / 1.48;
        int alpha = (int) (215 * strength(cx, cy, cz) * fade * fade);
        if (alpha <= 3) return 0;
        // 白 → 橙へ冷めていく
        double k = Math.min(1, a / 0.8);
        int g = (int) (255 - 110 * k), b = (int) (235 - 200 * k);
        return alpha << 24 | 0xFF0000 | g << 8 | b;
    }

    /** 揺れの角度（度）。axis は 0=ピッチ, 1=ヨー, 2=ロール */
    public static float shake(int axis, double cx, double cy, double cz) {
        double a = age();
        if (a > 3.0) return 0F;
        double amp = 3.5 * strength(cx, cy, cz) * (1 - a / 3.0) * (1 - a / 3.0);
        return (float) (amp * Math.sin(a * (47 + axis * 13) + axis * 2.1));
    }
}
