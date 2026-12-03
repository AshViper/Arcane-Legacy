package com.arcanelegacy.fx;

/**
 * 重圧のエリアの下向きの重力の形と動き（MC 非依存）。各ローダーの ClockRenderer が加算合成で描く。
 * 加速して落ちる光の筋、地面へ降り続ける輪、縁を下へ流れる矢印。座標はエリア中心の地面が原点。
 */
public final class PressMesh {
    private static final double HEIGHT = 9.0;
    private static final int STREAKS = 220, RINGS = 4, SEGMENTS = 64, ARROWS = 16;
    private static final float[] BLUE = {0.38F, 0.48F, 1.0F};
    private static final float[] VIOLET = {0.62F, 0.36F, 1.0F};
    private static final double TAU = Math.PI * 2;

    private PressMesh() {}

    public static void draw(BlackHoleMesh.Out out, double age, int duration, double r) {
        float fade = (float) Math.max(0, Math.min(1, Math.min(age / 6, (duration - age) / 15)));
        if (fade <= 0) return;
        // 落ちる筋: 下へ行くほど速く、長くなる
        for (int i = 0; i < STREAKS; i++) {
            double a = rand(i, 0) * TAU, d = Math.sqrt(rand(i, 1)) * r;
            double x = Math.cos(a) * d, z = Math.sin(a) * d;
            double t = (age / (14 + rand(i, 2) * 8) + rand(i, 3)) % 1.0;
            double y = HEIGHT * (1 - t * t);
            double length = 0.4 + 2.2 * t;
            float alpha = 0.7F * fade * (float) Math.min(1, t * 4);
            double w = 0.04;
            band(out, BLUE, x - w, y, z, x + w, y, z, length, alpha);
            band(out, BLUE, x, y, z - w, x, y, z + w, length, alpha);
        }
        // 上から地面へ降り続ける輪
        for (int k = 0; k < RINGS; k++) {
            double t = (age / 24 + (double) k / RINGS) % 1.0;
            double y = 0.1 + HEIGHT * 0.8 * (1 - t * t);
            float alpha = 0.55F * fade * (float) Math.min(1, t * 3);
            for (int i = 0; i < SEGMENTS; i++) {
                double a = TAU * i / SEGMENTS, b = TAU * (i + 1) / SEGMENTS;
                double x0 = Math.cos(a) * r, z0 = Math.sin(a) * r, x1 = Math.cos(b) * r, z1 = Math.sin(b) * r;
                band(out, VIOLET, x0, y, z0, x1, y, z1, 0.5, alpha);
            }
        }
        // 縁を下へ流れる矢印（∨）
        for (int i = 0; i < ARROWS; i++) {
            double a = TAU * i / ARROWS;
            double x = Math.cos(a) * r, z = Math.sin(a) * r;
            double sx = -Math.sin(a) * 0.6, sz = Math.cos(a) * 0.6;
            for (int k = 0; k < 3; k++) {
                double t = (age / 20 + k / 3.0) % 1.0;
                double y = 0.2 + 4.5 * (1 - t);
                float alpha = 0.8F * fade * (float) Math.sin(Math.PI * t);
                band(out, BLUE, x - sx, y + 0.6, z - sz, x, y, z, 0.18, alpha);
                band(out, BLUE, x, y, z, x + sx, y + 0.6, z + sz, 0.18, alpha);
            }
        }
    }

    /** 2 点を結ぶ、縦に幅を持つ帯。下の辺が濃く上へ消える。表裏両面に出す */
    private static void band(BlackHoleMesh.Out out, float[] c, double x0, double y0, double z0,
                             double x1, double y1, double z1, double width, float alpha) {
        double[][] p = {{x0, y0, z0}, {x1, y1, z1}, {x1, y1 + width, z1}, {x0, y0 + width, z0}};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                int j = side == 0 ? i : 3 - i;
                out.vertex((float) p[j][0], (float) p[j][1], (float) p[j][2], c[0], c[1], c[2], j < 2 ? alpha : 0);
            }
        }
    }

    private static double rand(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7 + 2.9) * 43758.5453;
        return v - Math.floor(v);
    }
}
