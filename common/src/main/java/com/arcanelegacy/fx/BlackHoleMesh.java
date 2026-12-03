package com.arcanelegacy.fx;

import com.arcanelegacy.spell.BlackHoleRules;

/**
 * ブラックホールの形と色（MC 非依存）。両ローダーの BlackHoleRenderer が四角形の頂点を受け取って描く。
 * 座標は中心が原点。{@link #shadow} は不透明の黒、{@link #light} は加算合成で描く（この順に呼ぶ）。
 *
 * <p>参考にした現実の姿: 黒い影とそのふちの光子リング、内側ほど熱く（青白い）速く回る降着円盤、
 * こちらへ向かう側が明るく青くなるドップラー効果、重力レンズで影の上下に回り込んで見える円盤の裏側、
 * 回転軸の両側へ吹き出すジェット。
 */
public final class BlackHoleMesh {
    /** 頂点の出し先。4 回で四角形 1 枚 */
    public interface Out {
        void vertex(float x, float y, float z, float r, float g, float b, float a);
    }

    private static final int SEGMENTS = 96;
    private static final int RINGS = 14;

    private BlackHoleMesh() {}

    /** 黒い影の球 */
    public static void shadow(Out out, double age, int duration) {
        double radius = BlackHoleRules.SHADOW * BlackHoleRules.scale(age, duration);
        int lat = 24, lon = 48;
        for (int i = 0; i < lat; i++) {
            double a0 = Math.PI * i / lat - Math.PI / 2, a1 = Math.PI * (i + 1) / lat - Math.PI / 2;
            for (int j = 0; j < lon; j++) {
                double b0 = Math.PI * 2 * j / lon, b1 = Math.PI * 2 * (j + 1) / lon;
                black(out, radius, a0, b0);
                black(out, radius, a0, b1);
                black(out, radius, a1, b1);
                black(out, radius, a1, b0);
            }
        }
    }

    private static void black(Out out, double r, double lat, double lon) {
        out.vertex((float) (r * Math.cos(lat) * Math.cos(lon)), (float) (r * Math.sin(lat)),
                (float) (r * Math.cos(lat) * Math.sin(lon)), 0F, 0F, 0F, 1F);
    }

    /** 光るもの全部。(cx, cy, cz) は中心から見たカメラの位置 */
    public static void light(Out out, double age, int duration, double cx, double cy, double cz) {
        double scale = BlackHoleRules.scale(age, duration);
        if (scale <= 0.001) return;
        double len = Math.max(1e-3, Math.sqrt(cx * cx + cy * cy + cz * cz));
        double[] view = {cx / len, cy / len, cz / len};
        disk(out, age, scale, view);
        halo(out, age, scale, view);
        jets(out, age, scale, view);
    }

    // ---------------------------------------------------------------- 降着円盤

    /** 円盤の面の上の点。円盤は X 軸まわりに傾いている */
    private static double[] onDisk(double r, double a) {
        double x = r * Math.cos(a), z = r * Math.sin(a);
        return new double[]{x, z * Math.sin(BlackHoleRules.TILT), z * Math.cos(BlackHoleRules.TILT)};
    }

    private static void disk(Out out, double age, double scale, double[] view) {
        double in = BlackHoleRules.DISK_INNER, outer = BlackHoleRules.DISK_OUTER;
        for (int i = 0; i < RINGS; i++) {
            double k0 = i / (double) RINGS, k1 = (i + 1) / (double) RINGS;
            for (int j = 0; j < SEGMENTS; j++) {
                double a0 = Math.PI * 2 * j / SEGMENTS, a1 = Math.PI * 2 * (j + 1) / SEGMENTS;
                diskVertex(out, in + (outer - in) * k0, k0, a0, age, scale, view);
                diskVertex(out, in + (outer - in) * k1, k1, a0, age, scale, view);
                diskVertex(out, in + (outer - in) * k1, k1, a1, age, scale, view);
                diskVertex(out, in + (outer - in) * k0, k0, a1, age, scale, view);
                // 加算合成の型は裏面を捨てるので、裏向きにもう一度
                diskVertex(out, in + (outer - in) * k0, k0, a1, age, scale, view);
                diskVertex(out, in + (outer - in) * k1, k1, a1, age, scale, view);
                diskVertex(out, in + (outer - in) * k1, k1, a0, age, scale, view);
                diskVertex(out, in + (outer - in) * k0, k0, a0, age, scale, view);
            }
        }
    }

    private static void diskVertex(Out out, double r, double k, double a, double age, double scale, double[] view) {
        double[] p = onDisk(r * scale, a);
        // ケプラー回転: 角速度は r^-1.5 に比例し、内側ほど速い
        double w = 0.42 * Math.pow(BlackHoleRules.DISK_INNER / r, 1.5);
        double flow = a - w * age;
        double u = r / BlackHoleRules.DISK_INNER * 1.35;
        double clumps = 0.72 + 0.18 * Math.sin(flow * 3 + u * 4.0) + 0.10 * Math.sin(flow * 7 - u * 9.0);
        // ドップラー: ガスの進む向きがカメラ側なら明るく、遠ざかる側は暗い
        double[] v = onDisk(1, a + Math.PI / 2);
        double toward = v[0] * view[0] + v[1] * view[1] + v[2] * view[2];
        double speed = Math.sqrt(BlackHoleRules.DISK_INNER / r);
        double beam = Math.pow(1 + 0.55 * toward * speed, 2.2);
        double edge = k < 0.001 ? 0.6 : Math.pow(1 - k, 1.3);
        emit(out, p[0], p[1], p[2], heat(k, toward * speed), clamp(clumps * beam * edge));
    }

    /** 内側は青白く、外へ行くほど黄・橙・暗い赤。近づく側は青寄りになる */
    private static float[] heat(double k, double blueshift) {
        double t = clamp(k - 0.18 * blueshift);
        float[][] stops = {{0.85F, 0.92F, 1F}, {1F, 0.93F, 0.72F}, {1F, 0.58F, 0.18F}, {0.62F, 0.14F, 0.05F}};
        double s = t * (stops.length - 1);
        int i = Math.min(stops.length - 2, (int) s);
        float f = (float) (s - i);
        return new float[]{
                stops[i][0] + (stops[i + 1][0] - stops[i][0]) * f,
                stops[i][1] + (stops[i + 1][1] - stops[i][1]) * f,
                stops[i][2] + (stops[i + 1][2] - stops[i][2]) * f};
    }

    // ---------------------------------------------------------------- 光子リングと重力レンズ

    /** カメラに向いた輪。影のすぐ外の細い光子リングと、上下に回り込んで見える円盤の裏側 */
    private static void halo(Out out, double age, double scale, double[] view) {
        double[] right = cross(new double[]{0, 1, 0}, view);
        if (Math.abs(right[0]) + Math.abs(right[1]) + Math.abs(right[2]) < 1e-3) right = new double[]{1, 0, 0};
        right = normalize(right);
        double[] up = cross(view, right);
        double s = BlackHoleRules.SHADOW * scale;
        // 円盤を真横から見るほど、裏側の像は大きく持ち上がって見える
        double axis = view[1] * Math.cos(BlackHoleRules.TILT) - view[2] * Math.sin(BlackHoleRules.TILT);
        double edgeOn = 1 - Math.abs(axis);

        // 光子リング: 内へ細く鋭く、外へ薄くにじむ
        band(out, right, up, s * 1.01, s * 1.07, age, 0, 0.95, new float[]{1F, 0.96F, 0.86F}, false);
        band(out, right, up, s * 1.07, s * 1.28, age, 0.95, 0, new float[]{1F, 0.75F, 0.4F}, false);
        // レンズ像
        band(out, right, up, s * 1.12, s * 1.55, age, 0.15, 0.85 * edgeOn, new float[]{1F, 0.82F, 0.5F}, true);
        band(out, right, up, s * 1.55, s * 2.15, age, 0.85 * edgeOn, 0, new float[]{1F, 0.5F, 0.14F}, true);
    }

    private static void band(Out out, double[] right, double[] up, double r0, double r1, double age,
                             double alpha0, double alpha1, float[] color, boolean lensed) {
        for (int j = 0; j < SEGMENTS; j++) {
            double a0 = Math.PI * 2 * j / SEGMENTS, a1 = Math.PI * 2 * (j + 1) / SEGMENTS;
            bandVertex(out, right, up, r0, a0, age, alpha0, color, lensed);
            bandVertex(out, right, up, r1, a0, age, alpha1, color, lensed);
            bandVertex(out, right, up, r1, a1, age, alpha1, color, lensed);
            bandVertex(out, right, up, r0, a1, age, alpha0, color, lensed);
            bandVertex(out, right, up, r0, a1, age, alpha0, color, lensed);
            bandVertex(out, right, up, r1, a1, age, alpha1, color, lensed);
            bandVertex(out, right, up, r1, a0, age, alpha1, color, lensed);
            bandVertex(out, right, up, r0, a0, age, alpha0, color, lensed);
        }
    }

    private static void bandVertex(Out out, double[] right, double[] up, double r, double a, double age,
                                   double alpha, float[] color, boolean lensed) {
        double c = Math.cos(a), s = Math.sin(a);
        double k = 0.85 + 0.15 * Math.sin(a * 5 - age * 0.3);
        if (lensed) {
            // 上の弧が大きく明るく、下の弧は弱い。左右は円盤の本体につながるので消す
            k *= s > 0 ? Math.pow(s, 0.6) : 0.45 * Math.pow(-s, 1.2);
        }
        emit(out, (right[0] * c + up[0] * s) * r, (right[1] * c + up[1] * s) * r, (right[2] * c + up[2] * s) * r,
                color, clamp(alpha * k));
    }

    // ---------------------------------------------------------------- ジェット

    private static void jets(Out out, double age, double scale, double[] view) {
        double[] axis = {0, Math.cos(BlackHoleRules.TILT), -Math.sin(BlackHoleRules.TILT)};
        double[] side = cross(axis, view);
        if (Math.abs(side[0]) + Math.abs(side[1]) + Math.abs(side[2]) < 1e-3) return;
        side = normalize(side);
        int parts = 12;
        float[] color = {0.55F, 0.68F, 1F};
        for (int dir = -1; dir <= 1; dir += 2) {
            for (int i = 0; i < parts; i++) {
                double t0 = i / (double) parts, t1 = (i + 1) / (double) parts;
                for (int half = -1; half <= 1; half += 2) {
                    jetVertex(out, axis, side, dir, t0, 0, age, scale, color);
                    jetVertex(out, axis, side, dir, t1, 0, age, scale, color);
                    jetVertex(out, axis, side, dir, t1, half, age, scale, color);
                    jetVertex(out, axis, side, dir, t0, half, age, scale, color);
                    jetVertex(out, axis, side, dir, t0, half, age, scale, color);
                    jetVertex(out, axis, side, dir, t1, half, age, scale, color);
                    jetVertex(out, axis, side, dir, t1, 0, age, scale, color);
                    jetVertex(out, axis, side, dir, t0, 0, age, scale, color);
                }
            }
        }
    }

    private static void jetVertex(Out out, double[] axis, double[] side, int dir, double t, int half, double age,
                                  double scale, float[] color) {
        double along = dir * (BlackHoleRules.SHADOW * 0.9 + BlackHoleRules.JET_LENGTH * t) * scale;
        double width = half * (0.35 + 1.3 * t) * scale;
        // 外へ流れる濃淡
        double knots = 0.75 + 0.25 * Math.sin(t * 18 - age * 0.9);
        double alpha = half == 0 ? 0.7 * Math.pow(1 - t, 1.4) * knots : 0;
        emit(out, axis[0] * along + side[0] * width, axis[1] * along + side[1] * width,
                axis[2] * along + side[2] * width, color, clamp(alpha));
    }

    // ---------------------------------------------------------------- 小道具

    private static void emit(Out out, double x, double y, double z, float[] color, double alpha) {
        out.vertex((float) x, (float) y, (float) z, color[0], color[1], color[2], (float) alpha);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] normalize(double[] v) {
        double l = Math.max(1e-9, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]));
        return new double[]{v[0] / l, v[1] / l, v[2] / l};
    }
}
