package com.arcanelegacy.fx;

import static com.arcanelegacy.fx.DomainVfxParams.*;

/**
 * 展開型の領域の演出（MC 非依存）。小さい陣が順に点く → 頭上の巨大な陣 → 漂う粒子 → 逆順に消える。
 * すべて経過時間だけから決まるので、クライアントの描画で完結する。座標は領域の中心の地面が原点。
 */
public final class DomainVfx {
    /** 魔法陣の板 1 枚。yaw/tilt は度（tilt 90 で水平） */
    public interface Circles {
        void circle(boolean giant, double x, double y, double z, float yaw, float tilt, float spin, float size, float alpha);
    }

    private DomainVfx() {}

    public static void circles(Circles out, float age, int duration) {
        for (int i = 0; i < SMALL_COUNT; i++) {
            float a = small(i, age, duration);
            if (a <= 0) continue;
            double[] p = smallPos(i);
            float yaw = (float) Math.toDegrees(Math.atan2(-p[0], -p[2])) + (float) (rand(i, 4) - 0.5) * 2 * SMALL_TILT;
            float tilt = (float) (rand(i, 5) - 0.5) * 2 * SMALL_TILT;
            float spin = age * SMALL_SPIN * (i % 2 == 0 ? 1 : -1);
            out.circle(false, p[0], p[1], p[2], yaw, tilt, spin, (float) p[3] * (0.5F + 0.5F * a), a * CIRCLE_ALPHA);
        }
        float g = giant(age, duration);
        if (g > 0) {
            out.circle(true, 0, GIANT_HEIGHT, 0, 0, 90, age * GIANT_SPIN,
                    (float) GIANT_SIZE * (0.3F + 0.7F * g), g * CIRCLE_ALPHA);
        }
    }

    /** 漂う粒子（加算合成の色つき四角形） */
    public static void motes(BlackHoleMesh.Out out, float[] color, float age, int duration) {
        // 粒子は小陣が点き始めた時から漂い、最後の小陣と一緒に消える
        float drift = clamp(age / 30F) * small(0, Math.max(age, SMALL_OPEN), duration);
        if (drift <= 0) return;
        for (int i = 0; i < MOTES; i++) {
            double a = rand(i, 20) * Math.PI * 2 + age * 0.002, d = Math.sqrt(rand(i, 21)) * SMALL_DIST_MAX;
            double y = 0.5 + rand(i, 22) * (GIANT_HEIGHT - 1.5) + Math.sin(age * 0.03 + i) * 0.4;
            float twinkle = (float) (0.6 + 0.4 * Math.sin(age * 0.12 + i * 1.7));
            double x = Math.cos(a) * d, z = Math.sin(a) * d, s = MOTE_SIZE;
            float al = MOTE_ALPHA * drift * twinkle;
            // どこから見ても見えるように、直交する 3 枚
            quad(out, x, y, z, s, 0, 0, 0, s, 0, al, color);
            quad(out, x, y, z, 0, 0, s, 0, s, 0, al, color);
            quad(out, x, y, z, s, 0, 0, 0, 0, s, al, color);
        }
    }

    /** 中心 (x,y,z) と半分の辺 u・v の四角形を表裏両面に出す */
    private static void quad(BlackHoleMesh.Out out, double x, double y, double z, double ux, double uy, double uz,
                             double vx, double vy, double vz, float alpha, float[] color) {
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                int[] c = corners[side == 0 ? i : 3 - i];
                out.vertex((float) (x + c[0] * ux + c[1] * vx), (float) (y + c[0] * uy + c[1] * vy),
                        (float) (z + c[0] * uz + c[1] * vz),
                        color[0], color[1], color[2], alpha);
            }
        }
    }

    private static int giantStart() {
        return (SMALL_COUNT - 1) * SMALL_INTERVAL + SMALL_OPEN;
    }

    /** 消え始める時刻（巨大な陣が最初） */
    private static int closeStart(int duration) {
        return duration - (GIANT_CLOSE + (SMALL_COUNT - 1) * SMALL_CLOSE_INTERVAL + SMALL_CLOSE);
    }

    private static float giant(float age, int duration) {
        float in = ease((age - giantStart()) / GIANT_OPEN);
        return in * (1 - clamp((age - closeStart(duration)) / GIANT_CLOSE));
    }

    /** i 番目の小陣の明るさ。後に点いたものほど先に消える */
    private static float small(int i, float age, int duration) {
        float in = ease((age - i * SMALL_INTERVAL) / SMALL_OPEN);
        float start = closeStart(duration) + GIANT_CLOSE + (SMALL_COUNT - 1 - i) * SMALL_CLOSE_INTERVAL;
        return in * (1 - clamp((age - start) / SMALL_CLOSE));
    }

    /** {x, y, z, 半径} */
    private static double[] smallPos(int i) {
        // 方位は均等割りに揺らぎ。点く順が隣り合わないように 3 つ飛ばし
        double a = Math.PI * 2 * ((i * 3 % SMALL_COUNT) + (rand(i, 0) - 0.5) * 0.6) / SMALL_COUNT;
        double d = lerp(SMALL_DIST_MIN, SMALL_DIST_MAX, rand(i, 1));
        return new double[] {Math.cos(a) * d, lerp(SMALL_HEIGHT_MIN, SMALL_HEIGHT_MAX, rand(i, 2)), Math.sin(a) * d,
                lerp(SMALL_SIZE_MIN, SMALL_SIZE_MAX, rand(i, 3))};
    }

    /** 毎回同じ値になる 0〜1 の乱数 */
    private static double rand(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7 + 1.3) * 43758.5453;
        return v - Math.floor(v);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static float clamp(float v) {
        return Math.max(0F, Math.min(1F, v));
    }

    private static float ease(float v) {
        float p = 1 - clamp(v);
        return 1 - p * p * p;
    }
}
