package com.arcanelegacy.fx;

import com.arcanelegacy.spell.Element;

import java.util.Random;

import static com.arcanelegacy.fx.FxSprite.*;

/**
 * エクスプロージョンの時間つき演出（MC 非依存）。サーバーが毎 tick {@link #tick} を呼ぶ。
 * 溜め（{@link #CHARGE_TICKS}）→ 起爆 → 火球と地表の衝撃 → きのこ雲が昇る → 残り火。
 */
public final class ExplosionFx {
    /** 起爆までの溜め（tick）。ダメージと地形破壊もこの tick で起きる */
    public static final int CHARGE_TICKS = 40;
    /** 演出全体の長さ（tick） */
    public static final int DURATION_TICKS = CHARGE_TICKS + 130;
    /** この大きさ以上の爆発の芯を出すと、クライアントが画面の閃光と揺れを始める（{@link ScreenShock}） */
    public static final double FLASH_CORE_SIZE = 20.0;

    private static final Element E = Element.EXPLOSION;
    private static final Random RND = new Random();

    private ExplosionFx() {}

    private static double rnd(double spread) {
        return (RND.nextDouble() * 2 - 1) * spread;
    }

    private static void placed(FxOut out, FxSprite s, double x, double y, double z, double size, int life) {
        out.emit(E, s, x, y, z, size, life, 0);
    }

    private static double easeOut(double t) {
        double u = 1 - Math.min(1, Math.max(0, t));
        return 1 - u * u * u;
    }

    /** t は詠唱の魔法陣が放たれてからの tick。r は爆風の半径、(x, y, z) は爆心の地面 */
    public static void tick(FxOut out, int t, double x, double y, double z, double r) {
        if (t < CHARGE_TICKS) charge(out, t, x, y, z, r);
        else blast(out, t - CHARGE_TICKS, x, y, z, r);
    }

    /** 溜め: 地面と空に魔法陣が重なり、光が爆心へ吸い込まれて芯が膨らむ */
    private static void charge(FxOut out, int t, double x, double y, double z, double r) {
        double k = t / (double) CHARGE_TICKS;
        if (t == 0) placed(out, SIGIL, x, y + 0.05, z, r * 0.5, CHARGE_TICKS + 8);
        // 空に 3 段の魔法陣が順に現れる
        if (t == 8) placed(out, SIGIL, x, y + 7, z, r * 0.3, CHARGE_TICKS - 8);
        if (t == 16) placed(out, SIGIL, x, y + 12, z, r * 0.22, CHARGE_TICKS - 16);
        if (t == 24) placed(out, SIGIL, x, y + 16, z, r * 0.14, CHARGE_TICKS - 24);
        int n = 6 + (int) (k * 14);
        for (int i = 0; i < n; i++) {
            double a = RND.nextDouble() * Math.PI * 2, up = RND.nextDouble();
            double d = 5 + RND.nextDouble() * 6;
            double h = Math.sqrt(1 - up * up);
            double ox = Math.cos(a) * h * d, oy = up * d, oz = Math.sin(a) * h * d;
            out.emit(E, i % 3 == 0 ? STREAK : SPARK, x + ox, y + 1.5 + oy, z + oz, -ox / 5.5, -oy / 5.5, -oz / 5.5);
        }
        if (t % 3 == 0) placed(out, CORE, x, y + 1.5, z, 0.6 + k * k * 4.0, 6);
        if (t % 10 == 5) placed(out, SHOCKWAVE, x, y + 0.1, z, r * (0.3 + k * 0.4), 10);
        // 起爆直前の細い光の柱
        if (t >= CHARGE_TICKS - 8) {
            for (int i = 0; i < 12; i++) {
                out.emit(E, STREAK, x + rnd(0.4), y + i * 1.5, z + rnd(0.4), 0, 1.2, 0);
            }
        }
    }

    /** 起爆後。d は起爆からの tick */
    private static void blast(FxOut out, int d, double x, double y, double z, double r) {
        if (d == 0) detonate(out, x, y, z, r);

        // 火球: 半球状に膨らむ
        if (d < 18) {
            double fr = r * 0.55 * easeOut(d / 14.0);
            for (int i = 0; i < 7; i++) {
                double a = RND.nextDouble() * Math.PI * 2, up = RND.nextDouble();
                double h = Math.sqrt(1 - up * up);
                placed(out, PUFF, x + Math.cos(a) * h * fr, y + 1 + up * fr, z + Math.sin(a) * h * fr,
                        r * (0.13 + RND.nextDouble() * 0.08), 24 + RND.nextInt(10));
            }
            if (d % 4 == 0) placed(out, CORE, x, y + r * 0.25, z, Math.min(FLASH_CORE_SIZE - 1, fr * 1.1 + 3), 8);
        }

        // 地表を走る爆風の壁（土煙と炎が外へ広がる）
        if (d <= 26 && d % 2 == 0) {
            double rr = r * 1.35 * easeOut(d / 26.0);
            int n = 14 + (int) (rr * 0.8);
            double phase = RND.nextDouble();
            for (int i = 0; i < n; i++) {
                double a = (i + phase) * Math.PI * 2 / n, cx = Math.cos(a), cz = Math.sin(a);
                if (i % 2 == 0) placed(out, PUFF, x + cx * rr, y + 1.0, z + cz * rr, r * 0.085, 26 + RND.nextInt(10));
                else out.emit(E, FLAME, x + cx * rr, y + 0.4, z + cz * rr, cx * 0.35, 0.12, cz * 0.35);
            }
        }
        if (d == 6 || d == 12) placed(out, SHOCKWAVE, x, y + 0.2, z, r * 2.2, 22);

        // きのこ雲: 傘が昇りながら広がり、茎が下から追いかける
        double rise = easeOut((d - 4) / 70.0);
        double capY = y + 3 + r * 1.5 * rise;
        double capR = r * (0.2 + 0.4 * rise);
        if (d >= 4 && d <= 90 && d % 3 == 0) {
            // 傘の縁（ドーナツ）
            double phase = d * 0.11;
            for (int i = 0; i < 12; i++) {
                double a = phase + i * Math.PI * 2 / 12, cx = Math.cos(a), cz = Math.sin(a);
                placed(out, PUFF, x + cx * capR + rnd(1), capY + rnd(1), z + cz * capR + rnd(1), r * 0.14, 34);
            }
            // 傘の天井
            for (int i = 0; i < 5; i++) {
                placed(out, PUFF, x + rnd(capR * 0.6), capY + r * 0.12 + rnd(r * 0.08), z + rnd(capR * 0.6), r * 0.17, 34);
            }
            // 茎（根元は太く）
            for (int i = 0; i < 6; i++) {
                double f = (i + RND.nextDouble()) / 6.0;
                double w = r * (0.05 + 0.08 * (1 - f) * (1 - f));
                placed(out, PUFF, x + rnd(w), y + (capY - y) * f, z + rnd(w), r * 0.08 + w * 0.5, 30);
            }
        }
        if (d < 55 && d % 5 == 0) placed(out, CORE, x, capY, z, r * 0.35, 10);
        // 茎を取り巻く雲の輪
        if (d == 20 || d == 36) {
            double ry = y + (capY - y) * 0.55;
            placed(out, SHOCKWAVE, x, ry, z, r * 1.1, 30);
        }

        // 降り注ぐ火の粉と、爆心に残る炎
        if (d > 15 && d < 110) {
            for (int i = 0; i < 5; i++) {
                out.emit(E, MOTE, x + rnd(r * 0.8), y + 2 + RND.nextDouble() * r, z + rnd(r * 0.8),
                        rnd(0.1), -0.15, rnd(0.1));
            }
            for (int i = 0; i < 3; i++) {
                out.emit(E, FLAME, x + rnd(r * 0.4), y + 0.2, z + rnd(r * 0.4), 0, 0.1, 0);
            }
        }
    }

    /** 起爆の瞬間: 閃光・放射光・衝撃波・全方位への火花 */
    private static void detonate(FxOut out, double x, double y, double z, double r) {
        double cy = y + r * 0.25;
        placed(out, CORE, x, cy, z, Math.max(FLASH_CORE_SIZE, r * 1.4), 16);
        placed(out, CORE, x, cy, z, r * 0.8, 22);
        placed(out, BURST, x, cy, z, r * 2.4, 14);
        placed(out, BURST, x, cy + 3, z, r * 1.5, 10);
        placed(out, SHOCKWAVE, x, y + 0.08, z, r * 2.8, 26);
        placed(out, SHOCKWAVE, x, y + 0.14, z, r * 1.7, 18);
        placed(out, SHOCKWAVE, x, y + 0.2, z, r * 0.9, 12);
        for (int i = 0; i < 100; i++) {
            double vx = RND.nextGaussian(), vy = Math.abs(RND.nextGaussian()), vz = RND.nextGaussian();
            double s = (1.0 + RND.nextDouble() * 1.6) / Math.max(1e-3, Math.sqrt(vx * vx + vy * vy + vz * vz));
            FxSprite sprite = i % 4 == 0 ? STREAK : i % 4 == 1 ? WISP : i % 4 == 2 ? TWINKLE : SPARK;
            out.emit(E, sprite, x, cy, z, vx * s, vy * s, vz * s);
        }
    }
}
