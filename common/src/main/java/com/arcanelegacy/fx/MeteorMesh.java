package com.arcanelegacy.fx;

import com.arcanelegacy.spell.MeteorRules;

import static com.arcanelegacy.spell.MeteorRules.*;

/**
 * メテオの形と動き（MC 非依存）。座標は着弾点が原点。{@link #rock} は不透明の四角形、
 * {@link #light} は加算合成の四角形として描く。
 */
public final class MeteorMesh {
    private static final double TAU = Math.PI * 2;
    private static final int LAT = 10, LON = 16;

    private MeteorMesh() {}

    /** ごつごつした岩。割れ目の面は赤熱して光る */
    public static void rock(BlackHoleMesh.Out out, double age, float yaw) {
        if (age < OPEN_TICKS || age >= IMPACT_TICK) return;
        double[] p = MeteorRules.position(age, yaw);
        double size = ROCK * Math.min(1, (age - OPEN_TICKS) / 8);
        for (int i = 0; i < LAT; i++) {
            for (int j = 0; j < LON; j++) {
                double h = rand(i * LON + j, 1);
                float[] col = h > 0.8 ? new float[] {1.0F, 0.45F + (float) rand(i, j) * 0.3F, 0.08F}
                        : new float[] {0.16F + (float) h * 0.16F, 0.08F + (float) h * 0.07F, 0.06F + (float) h * 0.04F};
                // 進む側（下）の面ほど熱で赤い
                float heat = (float) Math.max(0, (i - LAT * 0.55) / (LAT * 0.45));
                float r = col[0] + (1 - col[0]) * heat * 0.6F, g = col[1] + 0.2F * heat * (1 - col[1]);
                for (int[] k : new int[][] {{0, 0}, {1, 0}, {1, 1}, {0, 1}}) {
                    vertexOnRock(out, p, size, i + k[0], j + k[1], age, 1.0, r, g, col[2], 1F);
                }
            }
        }
    }

    private static void vertexOnRock(BlackHoleMesh.Out out, double[] p, double size, int i, int j, double age,
                                     double scale, float r, float g, float b, float a) {
        double lat = Math.PI * i / LAT, lon = TAU * (j % LON) / LON;
        // 極は 1 点にまとめる
        double bump = (i == 0 || i == LAT) ? 1 : 0.72 + rand(i * LON + (j % LON), 2) * 0.5;
        double x = Math.sin(lat) * Math.cos(lon), y = Math.cos(lat), z = Math.sin(lat) * Math.sin(lon);
        double spin = age * 0.14, c = Math.cos(spin), s = Math.sin(spin);
        double y2 = y * c - z * s, z2 = y * s + z * c, d = size * bump * scale;
        out.vertex((float) (p[0] + x * d), (float) (p[1] + y2 * d), (float) (p[2] + z2 * d), r, g, b, a);
    }

    /** 空の陣、炎の尾、着弾の衝撃波・火柱・灼けた地割れ */
    public static void light(BlackHoleMesh.Out out, double age, float yaw, double radius) {
        skyCircle(out, age, yaw);
        if (age >= OPEN_TICKS && age < IMPACT_TICK) {
            double[] p = MeteorRules.position(age, yaw);
            double size = ROCK * Math.min(1, (age - OPEN_TICKS) / 8);
            glow(out, p, size, age);
            tail(out, p, yaw, size, age);
        } else if (age >= IMPACT_TICK) {
            impact(out, age - IMPACT_TICK, radius);
        }
    }

    /** 岩を包む炎の殻 */
    private static void glow(BlackHoleMesh.Out out, double[] p, double size, double age) {
        float[][] shells = {{1.18F, 1.0F, 0.55F, 0.12F, 0.30F}, {1.45F, 1.0F, 0.28F, 0.05F, 0.18F}, {1.9F, 0.8F, 0.10F, 0.02F, 0.09F}};
        for (float[] s : shells) {
            for (int i = 0; i < LAT; i++) {
                for (int j = 0; j < LON; j++) {
                    for (int side = 0; side < 2; side++) {
                        int[][] q = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
                        for (int k = 0; k < 4; k++) {
                            int[] v = q[side == 0 ? k : 3 - k];
                            vertexOnRock(out, p, size, i + v[0], j + v[1], age * 1.7, s[0], s[1], s[2], s[3], s[4]);
                        }
                    }
                }
            }
        }
    }

    /** 来た方向へ伸びて揺らめく炎の尾 */
    private static void tail(BlackHoleMesh.Out out, double[] p, float yaw, double size, double age) {
        double a = Math.toRadians(yaw);
        double[] back = unit(Math.sin(a) * SLANT, HEIGHT, -Math.cos(a) * SLANT);
        double[] u = unit(Math.cos(a), 0, Math.sin(a));
        double[] v = unit(back[1] * u[2] - back[2] * u[1], back[2] * u[0] - back[0] * u[2], back[0] * u[1] - back[1] * u[0]);
        double grow = Math.min(1, (age - OPEN_TICKS) / 16);
        for (int i = 0; i < 70; i++) {
            double phi = rand(i, 3) * TAU + age * 0.05, d = Math.sqrt(rand(i, 4)) * size;
            double flick = 0.7 + 0.3 * Math.sin(age * 0.9 + i * 2.1);
            double length = (6 + rand(i, 5) * 16) * grow * flick;
            double[] from = new double[3], to = new double[3];
            for (int k = 0; k < 3; k++) {
                double off = (u[k] * Math.cos(phi) + v[k] * Math.sin(phi)) * d;
                from[k] = p[k] + off;
                to[k] = p[k] + off * 1.8 + back[k] * length;
            }
            float g = (float) (0.18 + 0.6 * (1 - d / size));
            beam(out, from, to, 0.35 + rand(i, 6) * 0.35, 1.0F, g, 0.05F, 0.45F, 0F);
        }
    }

    /** 隕石が出てくる空の陣 */
    private static void skyCircle(BlackHoleMesh.Out out, double age, float yaw) {
        float fade = (float) Math.max(0, Math.min(1, Math.min(age / OPEN_TICKS, (IMPACT_TICK - 20 - age) / 14)));
        if (fade <= 0) return;
        double[] c = MeteorRules.position(0, yaw);
        double r = 9 * Math.min(1, age / OPEN_TICKS), turn = age * 0.05;
        for (double[] ring : new double[][] {{1.0, 0.35}, {0.82, 0.15}, {0.45, 0.2}}) {
            for (int i = 0; i < 72; i++) {
                beam(out, polar(c, r * ring[0], TAU * i / 72), polar(c, r * ring[0], TAU * (i + 1) / 72),
                        ring[1], 1.0F, 0.42F, 0.08F, 0.8F * fade, 0.8F * fade);
            }
        }
        for (int i = 0; i < 8; i++) {
            beam(out, polar(c, r * 0.82, turn + TAU * i / 8), polar(c, r * 0.82, turn + TAU * (i + 3) / 8),
                    0.14, 1.0F, 0.65F, 0.15F, 0.7F * fade, 0.7F * fade);
        }
    }

    private static void impact(BlackHoleMesh.Out out, double t, double radius) {
        // 広がる衝撃波（二重の壁）
        for (int k = 0; k < 2; k++) {
            double s = (t - k * 4) / 18;
            if (s <= 0 || s >= 1) continue;
            double r = radius * 2.2 * (1 - (1 - s) * (1 - s));
            wall(out, r, r * 1.04, 3.5 * (1 - s) + 0.5, 1.0F, 0.6F, 0.2F, (float) (0.8 * (1 - s)));
        }
        // 火柱
        double c = t / 34;
        if (c < 1) {
            float al = (float) (0.55 * (1 - c));
            double rise = Math.min(1, t / 8);
            wall(out, 4.0 * (1 - c * 0.5), 6.5 * (1 - c * 0.3), 22 * rise, 1.0F, 0.30F, 0.04F, al);
            wall(out, 2.2 * (1 - c * 0.5), 2.8, 28 * rise, 1.0F, 0.62F, 0.12F, al);
            wall(out, 0.9, 0.6, 34 * rise, 1.0F, 0.92F, 0.65F, al);
        }
        // 灼けた地割れ
        float heat = (float) Math.max(0, 1 - t / AFTER_TICKS);
        double reach = Math.min(1, t / 6);
        for (int i = 0; i < 14; i++) {
            double a = TAU * i / 14 + rand(i, 7) * 0.4;
            double[] prev = {0, 0.08, 0};
            double len = radius * (0.6 + rand(i, 8) * 0.5) * reach;
            for (int s = 1; s <= 5; s++) {
                double bend = a + (rand(i * 5 + s, 9) - 0.5) * 0.5, d = len * s / 5;
                double[] next = {Math.cos(bend) * d, 0.08, Math.sin(bend) * d};
                beam(out, prev, next, 0.35 * (1 - s / 6.0), 1.0F, 0.2F + 0.5F * heat, 0.03F, 0.9F * heat, 0.9F * heat);
                prev = next;
            }
        }
    }

    /** 下の半径 r0 から上の半径 r1 へ立ち上がり、上へ消える筒 */
    private static void wall(BlackHoleMesh.Out out, double r0, double r1, double h, float r, float g, float b, float a) {
        for (int i = 0; i < 48; i++) {
            double x = TAU * i / 48, y = TAU * (i + 1) / 48;
            double[][] q = {{Math.cos(x) * r0, 0, Math.sin(x) * r0}, {Math.cos(y) * r0, 0, Math.sin(y) * r0},
                    {Math.cos(y) * r1, h, Math.sin(y) * r1}, {Math.cos(x) * r1, h, Math.sin(x) * r1}};
            both(out, q, r, g, b, a, 0F);
        }
    }

    /** 2 点を結ぶ光の帯。どこから見ても見えるように十字に 2 枚 */
    private static void beam(BlackHoleMesh.Out out, double[] a, double[] z, double width,
                             float r, float g, float b, float alphaFrom, float alphaTo) {
        double[] d = unit(z[0] - a[0], z[1] - a[1], z[2] - a[2]);
        double[] u = Math.abs(d[1]) > 0.9 ? unit(d[1], -d[0], 0) : unit(-d[2], 0, d[0]);
        double[] v = unit(d[1] * u[2] - d[2] * u[1], d[2] * u[0] - d[0] * u[2], d[0] * u[1] - d[1] * u[0]);
        for (double[] side : new double[][] {u, v}) {
            double w = width / 2;
            double[][] q = {{a[0] - side[0] * w, a[1] - side[1] * w, a[2] - side[2] * w},
                    {a[0] + side[0] * w, a[1] + side[1] * w, a[2] + side[2] * w},
                    {z[0] + side[0] * w, z[1] + side[1] * w, z[2] + side[2] * w},
                    {z[0] - side[0] * w, z[1] - side[1] * w, z[2] - side[2] * w}};
            both(out, q, r, g, b, alphaFrom, alphaTo);
        }
    }

    /** 表裏両面。頂点 0・1 は a0、2・3 は a1 の濃さ */
    private static void both(BlackHoleMesh.Out out, double[][] q, float r, float g, float b, float a0, float a1) {
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 4; i++) {
                int j = side == 0 ? i : 3 - i;
                out.vertex((float) q[j][0], (float) q[j][1], (float) q[j][2], r, g, b, j < 2 ? a0 : a1);
            }
        }
    }

    private static double[] polar(double[] c, double r, double a) {
        return new double[] {c[0] + Math.cos(a) * r, c[1], c[2] + Math.sin(a) * r};
    }

    private static double[] unit(double x, double y, double z) {
        double l = Math.max(1e-6, Math.sqrt(x * x + y * y + z * z));
        return new double[] {x / l, y / l, z / l};
    }

    private static double rand(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7 + 4.2) * 43758.5453;
        return v - Math.floor(v);
    }
}
