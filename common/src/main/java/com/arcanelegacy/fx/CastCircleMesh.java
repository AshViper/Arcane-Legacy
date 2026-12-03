package com.arcanelegacy.fx;

import com.arcanelegacy.effect.MagicCircleRules;

/**
 * 詠唱の魔法陣に足す光の線画（MC 非依存）。各ローダーの MagicCircleRenderer が加算合成で描く。
 * 陣の面は XY 平面。規模（tier）が上がるほど層が増え、詠唱の進みに合わせて順に現れる。
 * 2: 二重の輪と目盛り / 3: 六芒星と巡る小円 / 4: 外周の大輪・十二芒の星・手前に浮かぶ第二の陣。
 */
public final class CastCircleMesh {
    private static final double TAU = Math.PI * 2;
    private static final int SEGMENTS = 72;

    private CastCircleMesh() {}

    /**
     * @param r     本体の陣の半径
     * @param lift  陣から浮かせる向き（Z の符号）
     */
    public static void draw(BlackHoleMesh.Out out, int tier, int color, float age, int releaseTick,
                            float r, float alpha, float lift) {
        if (tier < 2 || r <= 0 || alpha <= 0) return;
        Pen p = new Pen(out, color);
        double spin = age * 0.03;
        double w = r * 0.014;

        float a = alpha * MagicCircleRules.reveal(age, releaseTick, 0.1F);
        if (a > 0) {
            p.ring(0, 0, r * 1.08, w, 0, a);
            p.ring(0, 0, r * 1.2, w, 0, a);
            int ticks = 36;
            for (int i = 0; i < ticks; i++) {
                double t = TAU * i / ticks + spin;
                p.line(Math.cos(t) * r * 1.09, Math.sin(t) * r * 1.09,
                        Math.cos(t + 0.06) * r * 1.19, Math.sin(t + 0.06) * r * 1.19, w, 0, a);
            }
        }
        if (tier < 3) return;

        a = alpha * MagicCircleRules.reveal(age, releaseTick, 0.3F);
        if (a > 0) {
            p.star(r * 1.07, 6, 2, -spin * 1.4, w, lift * 0.05, a);
            for (int i = 0; i < 6; i++) {
                double t = TAU * i / 6 + spin * 1.2;
                double x = Math.cos(t) * r * 1.42, y = Math.sin(t) * r * 1.42;
                p.ring(x, y, r * 0.2, w, 0, a);
                p.star(x, y, r * 0.2, 3, 1, -spin * 4, w, 0, a);
            }
        }
        if (tier < 4) return;

        a = alpha * MagicCircleRules.reveal(age, releaseTick, 0.5F);
        if (a > 0) {
            p.ring(0, 0, r * 1.66, w * 1.5, 0, a);
            p.ring(0, 0, r * 1.84, w, 0, a);
            int runes = 24;
            for (int i = 0; i < runes; i++) {
                double t = TAU * i / runes - spin * 0.7;
                // 輪の間に並ぶ文字らしい小さな図形
                p.star(Math.cos(t) * r * 1.75, Math.sin(t) * r * 1.75, r * 0.06,
                        3 + i % 3, 1, t * 2, w * 0.7, 0, a);
            }
            p.star(r * 1.65, 12, 5, spin * 0.5, w, 0, a * 0.8F);
        }
        a = alpha * MagicCircleRules.reveal(age, releaseTick, 0.7F);
        if (a > 0) {
            // 手前（地面の陣なら上）に浮かぶ第二の陣
            double z = lift * r * 0.45;
            p.ring(0, 0, r * 0.8, w, z, a);
            p.ring(0, 0, r * 0.68, w, z, a);
            p.star(r * 0.8, 8, 3, spin * 2, w, z, a);
        }
    }

    private record Pen(BlackHoleMesh.Out out, float red, float green, float blue) {
        Pen(BlackHoleMesh.Out out, int color) {
            this(out, ((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F);
        }

        void ring(double cx, double cy, double r, double width, double z, float alpha) {
            int n = r < 0.5 ? SEGMENTS / 4 : SEGMENTS;
            for (int i = 0; i < n; i++) {
                double a = TAU * i / n, b = TAU * (i + 1) / n;
                line(cx + Math.cos(a) * r, cy + Math.sin(a) * r, cx + Math.cos(b) * r, cy + Math.sin(b) * r,
                        width, z, alpha);
            }
        }

        void star(double r, int points, int step, double angle, double width, double z, float alpha) {
            star(0, 0, r, points, step, angle, width, z, alpha);
        }

        /** points 個の頂点を step 個おきに結ぶ（step 1 なら多角形） */
        void star(double cx, double cy, double r, int points, int step, double angle, double width,
                  double z, float alpha) {
            for (int i = 0; i < points; i++) {
                double a = angle + TAU * i / points, b = angle + TAU * (i + step) / points;
                line(cx + Math.cos(a) * r, cy + Math.sin(a) * r, cx + Math.cos(b) * r, cy + Math.sin(b) * r,
                        width, z, alpha);
            }
        }

        /** 太さを持つ線。表裏両面に出す */
        void line(double x0, double y0, double x1, double y1, double width, double z, float alpha) {
            double dx = x1 - x0, dy = y1 - y0, len = Math.hypot(dx, dy);
            if (len < 1e-6) return;
            double nx = -dy / len * width, ny = dx / len * width;
            double[][] q = {{x0 + nx, y0 + ny}, {x0 - nx, y0 - ny}, {x1 - nx, y1 - ny}, {x1 + nx, y1 + ny}};
            for (int side = 0; side < 2; side++) {
                for (int i = 0; i < 4; i++) {
                    int j = side == 0 ? i : 3 - i;
                    out.vertex((float) q[j][0], (float) q[j][1], (float) z, red, green, blue, alpha);
                }
            }
        }
    }
}
