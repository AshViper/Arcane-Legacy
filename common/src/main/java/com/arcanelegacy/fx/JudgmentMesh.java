package com.arcanelegacy.fx;

import static com.arcanelegacy.spell.JudgmentRules.*;

/** 裁きの光の形（MC 非依存）。座標は着弾点が原点。すべて加算合成の四角形として描く。 */
public final class JudgmentMesh {
    private static final double TAU = Math.PI * 2;
    private static final int SIDES = 32;
    private static final int GOLD = 0xFFD860;

    private JudgmentMesh() {}

    public static void draw(BlackHoleMesh.Out out, double age) {
        float fade = (float) Math.max(0, Math.min(1, (END_TICK - age) / 20));
        if (fade <= 0) return;
        circles(out, age, fade);
        if (age >= BEAM_TICK) beam(out, age);
        if (age >= IMPACT_TICK) shockwave(out, age - IMPACT_TICK);
    }

    /** 天に重なる水平の魔法陣。下から順に開き、交互に回る */
    private static void circles(BlackHoleMesh.Out out, double age, float fade) {
        for (int i = 0; i < HEIGHTS.length; i++) {
            double local = age - i * CIRCLE_STEP;
            if (local <= 0) continue;
            double open = Math.min(1, local / 8);
            float r = (float) (RADII[i] * (1 - (1 - open) * (1 - open)));
            double height = HEIGHTS[i], turn = (i % 2 == 0 ? 1 : -1) * age * 0.02;
            double c = Math.cos(turn), s = Math.sin(turn);
            // CastCircleMesh は XY 平面に描くので、回しながら水平に倒す
            BlackHoleMesh.Out flat = (x, y, z, red, green, blue, a) -> out.vertex(
                    (float) (x * c - y * s), (float) (height + z), (float) (x * s + y * c), red, green, blue, a);
            // CastCircleMesh の最も外側の輪が r*1.84
            CastCircleMesh.draw(flat, 4, GOLD, (float) local, 16, r, fade, 0F);
            // 線を重ねて濃くする
            CastCircleMesh.draw(flat, 3, 0xFFF4C0, (float) local, 16, r * 0.62F, fade * 0.8F, 0F);
        }
    }

    /** 魔法陣を貫いて落ちる太い光線 */
    private static void beam(BlackHoleMesh.Out out, double age) {
        double fall = Math.min(1, (age - BEAM_TICK) / (IMPACT_TICK - BEAM_TICK));
        double bottom = TOP * (1 - fall);
        // 終わり際に細くなって消える
        double thin = Math.max(0, Math.min(1, (END_TICK - 6 - age) / 18));
        if (thin <= 0) return;
        double pulse = 1 + 0.06 * Math.sin(age * 1.7);
        double r = BEAM_RADIUS * thin * pulse;
        tube(out, r * 1.25, r * 1.25, bottom, TOP, 1.0F, 0.72F, 0.20F, 0.16F, 0.16F);
        tube(out, r, r, bottom, TOP, 1.0F, 0.84F, 0.36F, 0.34F, 0.34F);
        tube(out, r * 0.68, r * 0.68, bottom, TOP, 1.0F, 0.94F, 0.62F, 0.50F, 0.50F);
        tube(out, r * 0.36, r * 0.36, bottom, TOP, 1.0F, 1.0F, 0.94F, 0.80F, 0.80F);
        // 光線の中を駆け下りる輪
        for (int k = 0; k < 6; k++) {
            double y = TOP - ((age * 2.4 + k * TOP / 6) % TOP);
            if (y > bottom) tube(out, r * 1.5, r * 1.3, y, y + 0.45, 1.0F, 0.95F, 0.7F, 0.45F, 0F);
        }
    }

    /** 着弾点から広がる光の壁と立ち上がる裾 */
    private static void shockwave(BlackHoleMesh.Out out, double t) {
        for (int k = 0; k < 3; k++) {
            double s = (t - k * 5) / 16;
            if (s <= 0 || s >= 1) continue;
            double r = BEAM_RADIUS + 9 * (1 - (1 - s) * (1 - s));
            tube(out, r, r * 1.06, 0.05, 0.3 + 2.4 * (1 - s), 1.0F, 0.88F, 0.45F, (float) (0.8 * (1 - s)), 0F);
        }
        double s = t / 30;
        if (s < 1) tube(out, BEAM_RADIUS * (1.9 - 0.4 * s), BEAM_RADIUS, 0.05, 4.5 * (1 - s) + 0.5,
                1.0F, 0.9F, 0.55F, (float) (0.6 * (1 - s)), 0F);
    }

    /** 高さ y0（半径 r0・濃さ a0）から y1（半径 r1・濃さ a1）への筒。表裏両面 */
    private static void tube(BlackHoleMesh.Out out, double r0, double r1, double y0, double y1,
                             float r, float g, float b, float a0, float a1) {
        if (y1 <= y0) return;
        for (int i = 0; i < SIDES; i++) {
            double x = TAU * i / SIDES, y = TAU * (i + 1) / SIDES;
            double[][] q = {{Math.cos(x) * r0, y0, Math.sin(x) * r0}, {Math.cos(y) * r0, y0, Math.sin(y) * r0},
                    {Math.cos(y) * r1, y1, Math.sin(y) * r1}, {Math.cos(x) * r1, y1, Math.sin(x) * r1}};
            for (int side = 0; side < 2; side++) {
                for (int k = 0; k < 4; k++) {
                    int j = side == 0 ? k : 3 - k;
                    out.vertex((float) q[j][0], (float) q[j][1], (float) q[j][2], r, g, b, j < 2 ? a0 : a1);
                }
            }
        }
    }
}
