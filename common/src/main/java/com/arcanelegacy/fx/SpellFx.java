package com.arcanelegacy.fx;

import com.arcanelegacy.spell.AquaVeilRules;
import com.arcanelegacy.spell.BlackHoleRules;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.spell.ProminenceRules;

import java.util.Random;

import static com.arcanelegacy.fx.FxSprite.*;

/**
 * スペルごとの演出の振り付け（MC 非依存）。両ローダーの SpellCaster・弾・オーラから呼ぶ。
 * 粒子は {@link FxOut} に 1 粒ずつ出す。座標は (x, y, z) が足元・着弾点など、h は体の高さ。
 */
public final class SpellFx {
    private static final Random RND = new Random();

    private SpellFx() {}

    // ---------------------------------------------------------------- 小道具

    private static double rnd(double spread) {
        return (RND.nextDouble() * 2 - 1) * spread;
    }

    private static void placed(FxOut out, Element e, FxSprite s, double x, double y, double z, double size, int life) {
        out.emit(e, s, x, y, z, size, life, 0);
    }

    /** 中心から全方向へ飛び散る */
    private static void spray(FxOut out, Element e, FxSprite s, double x, double y, double z, int n,
                              double offset, double speed, double up) {
        for (int i = 0; i < n; i++) {
            double vx = RND.nextGaussian(), vy = RND.nextGaussian(), vz = RND.nextGaussian();
            double len = Math.max(1e-3, Math.sqrt(vx * vx + vy * vy + vz * vz));
            double sp = speed * (0.5 + RND.nextDouble() * 0.5) / len;
            out.emit(e, s, x + rnd(offset), y + rnd(offset), z + rnd(offset), vx * sp, vy * sp + up, vz * sp);
        }
    }

    /** 水平な輪の上に並べ、外向き outSpeed・上向き upSpeed で飛ばす */
    private static void ring(FxOut out, Element e, FxSprite s, double x, double y, double z, double r, int n,
                             double outSpeed, double upSpeed) {
        double phase = RND.nextDouble() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = phase + Math.PI * 2 * i / n, cx = Math.cos(a), cz = Math.sin(a);
            out.emit(e, s, x + cx * r, y, z + cz * r, cx * outSpeed, upSpeed, cz * outSpeed);
        }
    }

    /** a から b へ点を並べる（止まった粒） */
    private static void line(FxOut out, Element e, FxSprite s, double ax, double ay, double az,
                             double bx, double by, double bz, double step) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        int n = Math.max(1, (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) / step));
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            out.emit(e, s, ax + dx * t, ay + dy * t, az + dz * t, 0, 0, 0);
        }
    }

    /** 足元から体を巻いて昇る螺旋（strands 本） */
    private static void spiral(FxOut out, Element e, FxSprite s, double x, double y, double z, double h,
                               int strands, int perStrand, double r0, double r1, double turns, double up) {
        double phase = RND.nextDouble() * Math.PI * 2;
        for (int k = 0; k < strands; k++) {
            for (int i = 0; i <= perStrand; i++) {
                double t = i / (double) perStrand;
                double a = phase + t * Math.PI * 2 * turns + k * Math.PI * 2 / strands;
                double r = r0 + (r1 - r0) * t;
                out.emit(e, s, x + Math.cos(a) * r, y + t * h, z + Math.sin(a) * r, -Math.sin(a) * 0.03, up, Math.cos(a) * 0.03);
            }
        }
    }

    /** 縦に柱の絵を積む（下端 y、高さ h） */
    private static void column(FxOut out, Element e, double x, double y, double z, double h, double width, int life) {
        int n = Math.max(1, (int) Math.ceil(h / (width * 1.6)));
        double seg = h / n;
        for (int i = 0; i < n; i++) {
            placed(out, e, PILLAR, x, y + seg * (i + 0.5), z, seg * 0.62, life + i);
        }
    }

    // ---------------------------------------------------------------- 共通: 魔法陣

    /** 魔法陣が開いたとき: まわりから光の粒が中心へ吸い込まれる */
    public static void circleOpen(FxOut out, Element e, double x, double y, double z, boolean ground) {
        for (int i = 0; i < 18; i++) {
            double vx = RND.nextGaussian(), vy = ground ? Math.abs(RND.nextGaussian()) * 0.6 : RND.nextGaussian(), vz = RND.nextGaussian();
            double len = Math.max(1e-3, Math.sqrt(vx * vx + vy * vy + vz * vz));
            double d = 1.6 + RND.nextDouble() * 0.6;
            double px = vx / len * d, py = vy / len * d, pz = vz / len * d;
            out.emit(e, i % 3 == 0 ? TWINKLE : MOTE, x + px, y + py, z + pz, -px * 0.12, -py * 0.12, -pz * 0.12);
        }
        if (ground) {
            placed(out, e, SHOCKWAVE, x, y + 0.02, z, 1.8, 10);
        }
    }

    /** 魔法を放った瞬間: 魔法陣の中心で光がはじける */
    public static void circleRelease(FxOut out, Element e, double x, double y, double z, boolean ground) {
        placed(out, e, BURST, x, y + (ground ? 0.3 : 0), z, ground ? 1.2 : 1.0, 7);
        spray(out, e, TWINKLE, x, y + (ground ? 0.3 : 0), z, 6, 0.3, 0.18, 0.02);
        if (ground) {
            placed(out, e, SHOCKWAVE, x, y + 0.03, z, 2.6, 12);
        }
    }

    // ---------------------------------------------------------------- 火

    /** ファイアーボール発射: 前へ吹き出す火花と炎 */
    public static void fireballLaunch(FxOut out, double x, double y, double z, double dx, double dy, double dz) {
        Element e = Element.FIRE;
        placed(out, e, BURST, x, y, z, 0.9, 6);
        for (int i = 0; i < 14; i++) {
            double s = 0.25 + RND.nextDouble() * 0.35;
            out.emit(e, SPARK, x, y, z, dx * s + rnd(0.12), dy * s + rnd(0.12), dz * s + rnd(0.12));
        }
        for (int i = 0; i < 6; i++) {
            out.emit(e, FLAME, x + rnd(0.25), y + rnd(0.25), z + rnd(0.25), dx * 0.08, dy * 0.08 + 0.02, dz * 0.08);
        }
    }

    /** ファイアーボールの軌跡（クライアントで毎 tick）。v は弾の速度 */
    public static void fireballTrail(FxOut out, double x, double y, double z, double vx, double vy, double vz) {
        Element e = Element.FIRE;
        for (int i = 0; i < 2; i++) {
            double t = RND.nextDouble();
            out.emit(e, FLAME, x - vx * t + rnd(0.12), y - vy * t + rnd(0.12), z - vz * t + rnd(0.12),
                    rnd(0.01), 0.01, rnd(0.01));
        }
        out.emit(e, MOTE, x + rnd(0.2), y + rnd(0.2), z + rnd(0.2), rnd(0.04) - vx * 0.05, 0.02, rnd(0.04) - vz * 0.05);
        if (RND.nextInt(3) == 0) out.emit(e, TWINKLE, x + rnd(0.3), y + rnd(0.3), z + rnd(0.3), 0, 0, 0);
        if (RND.nextInt(4) == 0) out.emit(e, CLOUD, x - vx * 0.5, y - vy * 0.5, z - vz * 0.5, 0, 0.01, 0);
    }

    /** ファイアーボール着弾 */
    public static void fireballImpact(FxOut out, double x, double y, double z) {
        Element e = Element.FIRE;
        placed(out, e, CORE, x, y, z, 1.1, 5);
        placed(out, e, BURST, x, y, z, 2.0, 9);
        spray(out, e, SPARK, x, y, z, 22, 0.15, 0.45, 0.05);
        spray(out, e, FLAME, x, y, z, 10, 0.3, 0.12, 0.04);
        spray(out, e, MOTE, x, y, z, 12, 0.3, 0.2, 0.08);
        spray(out, e, CLOUD, x, y, z, 4, 0.3, 0.04, 0.02);
    }

    /** プロミネンス発動: 足元から炎の螺旋が噴き上がり、炎の輪が広がる */
    public static void prominenceRelease(FxOut out, double x, double y, double z, double h) {
        Element e = Element.FIRE;
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, 3.6, 16);
        placed(out, e, SIGIL, x, y + 0.04, z, 1.4, 28);
        spiral(out, e, FLAME, x, y, z, h * 1.3, 3, 14, 0.9, 0.35, 1.5, 0.06);
        ring(out, e, SPARK, x, y + 0.2, z, 0.5, 20, 0.35, 0.12);
        ring(out, e, WISP, x, y + h * 0.5, z, 0.7, 6, 0.05, 0.03);
        spray(out, e, MOTE, x, y + h * 0.6, z, 16, 0.4, 0.15, 0.12);
        placed(out, e, PILLAR, x, y + h * 0.55, z, h * 0.6, 10);
    }

    /** プロミネンス中（サーバーで毎 tick）: 体を巻いて昇る炎・火の粉・鼓動のような輪 */
    public static void prominenceAura(FxOut out, long now, double x, double y, double z, double h, double r) {
        Element e = Element.FIRE;
        int flames = 3;
        for (int k = 0; k < flames; k++) {
            double a = ProminenceRules.flameAngle(now, k, flames);
            double fh = ProminenceRules.flameHeight(now, k) * h;
            out.emit(e, FLAME, x + Math.cos(a) * r, y + fh, z + Math.sin(a) * r, 0, 0.02, 0);
        }
        if (now % 3 == 0) out.emit(e, MOTE, x + rnd(r), y + RND.nextDouble() * h, z + rnd(r), rnd(0.02), 0.05, rnd(0.02));
        if (now % 6 == 0) {
            double a = now * 0.3;
            out.emit(e, WISP, x + Math.cos(a) * r * 1.2, y + h * 0.5, z + Math.sin(a) * r * 1.2, -Math.sin(a) * 0.05, 0.02, Math.cos(a) * 0.05);
        }
        if (now % 40 == 0) placed(out, e, SHOCKWAVE, x, y + 0.05, z, 1.4, 14);
    }

    /** プロミネンス終了: 火が煙と火の粉になって消える */
    public static void prominenceEnd(FxOut out, double x, double y, double z, double h) {
        Element e = Element.FIRE;
        spray(out, e, CLOUD, x, y + h * 0.5, z, 6, 0.4, 0.04, 0.03);
        spray(out, e, MOTE, x, y + h * 0.5, z, 12, 0.4, 0.12, 0.06);
    }

    /** バーニング: 足元の紋章から火柱が噴き上がる */
    public static void burning(FxOut out, double x, double y, double z, double r, double h) {
        Element e = Element.FIRE;
        placed(out, e, SIGIL, x, y + 0.04, z, r * 1.2, 26);
        placed(out, e, SHOCKWAVE, x, y + 0.06, z, r * 1.8, 14);
        column(out, e, x, y, z, h, 0.8, 14);
        for (int i = 0; i < 36; i++) {
            double a = RND.nextDouble() * Math.PI * 2, d = Math.sqrt(RND.nextDouble()) * r * 0.7;
            out.emit(e, FLAME, x + Math.cos(a) * d, y + RND.nextDouble() * h * 0.6, z + Math.sin(a) * d,
                    rnd(0.02), 0.12 + RND.nextDouble() * 0.18, rnd(0.02));
        }
        ring(out, e, FLAME, x, y + 0.1, z, r * 0.8, 16, 0.08, 0.06);
        for (int i = 0; i < 12; i++) {
            out.emit(e, STREAK, x + rnd(r * 0.5), y + RND.nextDouble() * h * 0.5, z + rnd(r * 0.5), 0, 0.3 + RND.nextDouble() * 0.3, 0);
        }
        spray(out, e, SPARK, x, y + h * 0.4, z, 20, 0.5, 0.4, 0.15);
        spray(out, e, MOTE, x, y + h * 0.5, z, 14, 0.6, 0.15, 0.1);
        spray(out, e, CLOUD, x, y + h, z, 6, 0.5, 0.05, 0.03);
    }

    // ---------------------------------------------------------------- 水

    public static void aquaBoltLaunch(FxOut out, double x, double y, double z, double dx, double dy, double dz) {
        Element e = Element.WATER;
        placed(out, e, BURST, x, y, z, 0.9, 6);
        for (int i = 0; i < 16; i++) {
            double s = 0.2 + RND.nextDouble() * 0.3;
            out.emit(e, MOTE, x, y, z, dx * s + rnd(0.12), dy * s + rnd(0.12) + 0.05, dz * s + rnd(0.12));
        }
        spray(out, e, SPARK, x, y, z, 6, 0.3, 0.05, 0.02);
    }

    public static void aquaBoltTrail(FxOut out, double x, double y, double z, double vx, double vy, double vz) {
        Element e = Element.WATER;
        for (int i = 0; i < 2; i++) {
            double t = RND.nextDouble();
            out.emit(e, SPARK, x - vx * t + rnd(0.15), y - vy * t + rnd(0.15), z - vz * t + rnd(0.15), rnd(0.01), 0.01, rnd(0.01));
        }
        out.emit(e, MOTE, x + rnd(0.15), y + rnd(0.15), z + rnd(0.15), rnd(0.03), 0.04, rnd(0.03));
        if (RND.nextInt(2) == 0) {
            double a = RND.nextDouble() * Math.PI * 2;
            out.emit(e, WISP, x - vx * 0.4, y - vy * 0.4, z - vz * 0.4, Math.cos(a) * 0.02, 0, Math.sin(a) * 0.02);
        }
        if (RND.nextInt(3) == 0) out.emit(e, TWINKLE, x + rnd(0.3), y + rnd(0.3), z + rnd(0.3), 0, 0, 0);
    }

    public static void aquaBoltImpact(FxOut out, double x, double y, double z) {
        Element e = Element.WATER;
        placed(out, e, CORE, x, y, z, 0.9, 5);
        placed(out, e, BURST, x, y, z, 1.9, 9);
        spray(out, e, MOTE, x, y, z, 26, 0.15, 0.35, 0.15);
        spray(out, e, SPARK, x, y, z, 8, 0.3, 0.08, 0.02);
        spray(out, e, FLAME, x, y, z, 5, 0.2, 0.05, 0.08);
        spray(out, e, CLOUD, x, y, z, 4, 0.3, 0.04, 0.01);
    }

    /** アクアヴェール発動: 水の帯が体を巻き上がり、波紋が広がる */
    public static void aquaVeilRelease(FxOut out, double x, double y, double z, double h) {
        Element e = Element.WATER;
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, 3.4, 18);
        placed(out, e, SIGIL, x, y + 0.04, z, 1.4, 28);
        spiral(out, e, WISP, x, y, z, h * 1.2, 3, 10, 0.9, 0.5, 1.25, 0.04);
        ring(out, e, FLAME, x, y + 0.1, z, 0.6, 10, 0.1, 0.1);
        spray(out, e, SPARK, x, y + h * 0.4, z, 18, 0.5, 0.05, 0.04);
        for (int i = 0; i < 20; i++) {
            out.emit(e, MOTE, x + rnd(0.9), y + h + 0.6 + RND.nextDouble() * 0.6, z + rnd(0.9), 0, 0, 0);
        }
        placed(out, e, PILLAR, x, y + h * 0.55, z, h * 0.6, 10);
    }

    /** アクアヴェール中（サーバーで毎 tick）: 体のまわりを降りる水の帯・昇る泡 */
    public static void aquaVeilAura(FxOut out, long now, double x, double y, double z, double h, double r) {
        Element e = Element.WATER;
        int drops = 3;
        for (int k = 0; k < drops; k++) {
            double a = AquaVeilRules.dropAngle(now, k, drops);
            double dh = AquaVeilRules.dropHeight(now, k) * h;
            out.emit(e, MOTE, x + Math.cos(a) * r, y + dh, z + Math.sin(a) * r, 0, 0, 0);
        }
        if (now % 4 == 0) out.emit(e, SPARK, x + rnd(r), y + RND.nextDouble() * h * 0.5, z + rnd(r), 0, 0.02, 0);
        if (now % 7 == 0) {
            double a = -now * 0.25;
            out.emit(e, WISP, x + Math.cos(a) * r * 1.2, y + h * 0.4, z + Math.sin(a) * r * 1.2, Math.sin(a) * 0.04, 0.0, -Math.cos(a) * 0.04);
        }
        if (now % 50 == 0) placed(out, e, SHOCKWAVE, x, y + 0.05, z, 1.5, 16);
    }

    public static void aquaVeilEnd(FxOut out, double x, double y, double z, double h) {
        Element e = Element.WATER;
        spray(out, e, MOTE, x, y + h * 0.5, z, 20, 0.3, 0.2, 0.1);
        spray(out, e, CLOUD, x, y + h * 0.5, z, 4, 0.4, 0.03, 0.01);
    }

    /** ガイザー: 足元の紋章から水柱が噴き上がり、頂上から水が降り注ぐ */
    public static void geyser(FxOut out, double x, double y, double z, double r, double h) {
        Element e = Element.WATER;
        placed(out, e, SIGIL, x, y + 0.04, z, r * 1.2, 26);
        placed(out, e, SHOCKWAVE, x, y + 0.06, z, r * 2.0, 16);
        column(out, e, x, y, z, h, 0.8, 14);
        for (int i = 0; i < 18; i++) {
            out.emit(e, STREAK, x + rnd(r * 0.4), y + RND.nextDouble() * h * 0.4, z + rnd(r * 0.4), 0, 0.45 + RND.nextDouble() * 0.35, 0);
        }
        for (int i = 0; i < 36; i++) {
            double a = RND.nextDouble() * Math.PI * 2, s = 0.1 + RND.nextDouble() * 0.2;
            out.emit(e, MOTE, x + rnd(0.3), y + h, z + rnd(0.3), Math.cos(a) * s, 0.15 + RND.nextDouble() * 0.2, Math.sin(a) * s);
        }
        ring(out, e, FLAME, x, y + 0.1, z, r * 0.7, 10, 0.05, 0.12);
        spray(out, e, CLOUD, x, y + 0.3, z, 6, 0.6, 0.05, 0.01);
        spray(out, e, CLOUD, x, y + h, z, 4, 0.5, 0.05, 0.02);
        spray(out, e, SPARK, x, y + h * 0.5, z, 10, 0.5, 0.05, 0.05);
    }

    // ---------------------------------------------------------------- 雷・自然・光・闇

    /** サンダーボルト: 空から標的へ折れ曲がる稲妻、着弾の閃光と放電の輪 */
    public static void thunderbolt(FxOut out, double x, double y, double z, double h) {
        Element e = Element.LIGHTNING;
        double hx = x, hy = y + h * 0.5, hz = z;
        double tx = hx + RND.nextGaussian() * 1.2, ty = hy + 12, tz = hz + RND.nextGaussian() * 1.2;
        double px = tx, py = ty, pz = tz;
        int segs = 9;
        for (int i = 1; i <= segs; i++) {
            double t = i / (double) segs;
            double nx = tx + (hx - tx) * t, ny = ty + (hy - ty) * t, nz = tz + (hz - tz) * t;
            if (i < segs) {
                nx += RND.nextGaussian() * 0.5;
                nz += RND.nextGaussian() * 0.5;
            }
            line(out, e, MOTE, px, py, pz, nx, ny, nz, 0.22);
            placed(out, e, PILLAR, (px + nx) / 2, (py + ny) / 2, (pz + nz) / 2, (py - ny) * 0.65, 6);
            if (i > 2 && i < segs - 1 && RND.nextInt(3) == 0) {
                line(out, e, SPARK, nx, ny, nz, nx + RND.nextGaussian() * 1.4, ny - 1.2 - RND.nextDouble(), nz + RND.nextGaussian() * 1.4, 0.25);
            }
            px = nx;
            py = ny;
            pz = nz;
        }
        placed(out, e, CORE, hx, hy, hz, 1.6, 5);
        placed(out, e, BURST, hx, hy, hz, 2.4, 8);
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, 3.2, 10);
        spray(out, e, SPARK, hx, hy, hz, 26, 0.3, 0.5, 0.05);
        ring(out, e, FLAME, x, y + 0.1, z, 0.4, 12, 0.3, 0.04);
        spray(out, e, TWINKLE, hx, hy, hz, 8, 0.6, 0.1, 0.02);
        spray(out, e, CLOUD, tx, ty, tz, 6, 1.0, 0.04, 0);
    }

    /** リグロウス: 紋章から蔓が伸び、二重螺旋の蔓が昇って頭上で葉と花びらが舞う */
    public static void regrowth(FxOut out, double x, double y, double z, double h) {
        Element e = Element.NATURE;
        placed(out, e, SIGIL, x, y + 0.04, z, 1.6, 30);
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, 2.6, 16);
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            placed(out, e, PILLAR, x + Math.cos(a) * 1.0, y + 0.55, z + Math.sin(a) * 1.0, 0.6, 20 + k * 2);
        }
        spiral(out, e, FLAME, x, y, z, h * 1.15, 2, 14, 0.9, 0.45, 2.0, 0.01);
        spray(out, e, MOTE, x, y + h + 0.3, z, 16, 0.5, 0.12, 0.08);
        spray(out, e, SPARK, x, y + h + 0.3, z, 14, 0.5, 0.12, 0.08);
        for (int i = 0; i < 10; i++) {
            out.emit(e, TWINKLE, x + rnd(0.6), y + RND.nextDouble() * h, z + rnd(0.6), 0, 0.03, 0);
        }
        spray(out, e, CLOUD, x, y + 0.3, z, 4, 0.6, 0.03, 0.01);
    }

    /** レディアンス: 天から光の柱が降り、光の輪が広がって、照らした相手へ光が飛ぶ。targets は {x, y, z} の並び */
    public static void radiance(FxOut out, double x, double y, double z, double h, double radius, Iterable<double[]> targets) {
        Element e = Element.LIGHT;
        column(out, e, x, y, z, 9, 0.9, 14);
        double cy = y + h * 0.65;
        placed(out, e, CORE, x, cy, z, 1.8, 6);
        placed(out, e, BURST, x, cy, z, 2.6, 9);
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, radius, 18);
        placed(out, e, SHOCKWAVE, x, y + 0.08, z, radius * 0.55, 14);
        placed(out, e, SIGIL, x, y + 0.04, z, 1.6, 26);
        ring(out, e, SPARK, x, y + 0.6, z, 0.5, 28, radius / 14.0, 0.0);
        spray(out, e, MOTE, x, cy, z, 24, 1.2, 0.05, 0.03);
        for (int i = 0; i < 8; i++) {
            out.emit(e, FLAME, x + rnd(1.2), y + h + 1 + RND.nextDouble(), z + rnd(1.2), 0, 0, 0);
        }
        for (double[] t : targets) {
            line(out, e, MOTE, x, cy, z, t[0], t[1], t[2], 0.35);
            placed(out, e, BURST, t[0], t[1], t[2], 1.0, 7);
            spray(out, e, TWINKLE, t[0], t[1], t[2], 4, 0.3, 0.08, 0.02);
        }
    }

    /** 光の槍: 始点から終点まで光の線、両端で閃光 */
    public static void holyLance(FxOut out, double ax, double ay, double az, double bx, double by, double bz) {
        Element e = Element.LIGHT;
        line(out, e, CORE, ax, ay, az, bx, by, bz, 0.8);
        line(out, e, SPARK, ax, ay, az, bx, by, bz, 0.3);
        line(out, e, MOTE, ax, ay, az, bx, by, bz, 0.2);
        placed(out, e, BURST, ax, ay, az, 1.1, 6);
        placed(out, e, BURST, bx, by, bz, 1.8, 9);
        spray(out, e, TWINKLE, bx, by, bz, 10, 0.3, 0.15, 0.02);
    }

    /** 裁きの光: 紋章の上へ太い光の柱が落ち、光の輪が広がる */
    public static void judgment(FxOut out, double x, double y, double z, double r, double h) {
        Element e = Element.LIGHT;
        placed(out, e, SIGIL, x, y + 0.04, z, r * 0.9, 30);
        column(out, e, x, y, z, h, 1.8, 16);
        for (int k = 0; k < 6; k++) {
            double a = Math.PI * 2 * k / 6;
            column(out, e, x + Math.cos(a) * r * 0.7, y, z + Math.sin(a) * r * 0.7, h * 0.7, 0.5, 12);
        }
        placed(out, e, CORE, x, y + 1.0, z, r * 0.9, 8);
        placed(out, e, BURST, x, y + 1.0, z, r * 1.6, 12);
        placed(out, e, SHOCKWAVE, x, y + 0.06, z, r * 2.2, 16);
        spray(out, e, SPARK, x, y + 1.0, z, 40, 0.5, 0.55, 0.1);
        spray(out, e, MOTE, x, y + 1.0, z, 30, 1.0, 0.25, 0.12);
        spray(out, e, TWINKLE, x, y + 2.0, z, 16, 1.5, 0.1, 0.05);
    }

    /** 聖域（持続中、毎 tick）: 縁を回る光と昇る粒。間隔ごとに輪が広がる */
    public static void sanctuaryAura(FxOut out, long now, double x, double y, double z, double r) {
        Element e = Element.LIGHT;
        for (int k = 0; k < 4; k++) {
            double a = now * 0.08 + Math.PI * k / 2;
            out.emit(e, MOTE, x + Math.cos(a) * r, y + 0.1, z + Math.sin(a) * r, 0, 0.02, 0);
        }
        if (now % 3 == 0) {
            double a = RND.nextDouble() * Math.PI * 2, d = Math.sqrt(RND.nextDouble()) * r;
            out.emit(e, TWINKLE, x + Math.cos(a) * d, y + 0.1, z + Math.sin(a) * d, 0, 0.05, 0);
        }
        if (now % 20 == 0) {
            placed(out, e, SIGIL, x, y + 0.04, z, r * 0.9, 22);
            placed(out, e, SHOCKWAVE, x, y + 0.06, z, r * 2.0, 18);
        }
    }

    /** 光の盾: 体を巻く光と輪 */
    public static void lightShield(FxOut out, double x, double y, double z, double h) {
        Element e = Element.LIGHT;
        placed(out, e, SIGIL, x, y + 0.04, z, 1.4, 28);
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, 2.6, 16);
        spiral(out, e, WISP, x, y, z, h * 1.2, 3, 12, 0.9, 0.7, 1.5, 0.02);
        for (int j = 0; j < 3; j++) {
            ring(out, e, SPARK, x, y + h * (0.2 + j * 0.35), z, 0.8, 12, 0.01, 0);
        }
    }

    /** 光の盾の持続中: 体のまわりを回る2つの光 */
    public static void lightShieldAura(FxOut out, long now, double x, double y, double z, double h, double r) {
        Element e = Element.LIGHT;
        for (int k = 0; k < 2; k++) {
            double a = now * 0.2 + Math.PI * k;
            out.emit(e, MOTE, x + Math.cos(a) * r, y + h * 0.55, z + Math.sin(a) * r, 0, 0, 0);
        }
    }

    /** シャドウバインド: 目の紋章から影の鎖が伸びて標的に絡み、影の輪が締め付ける */
    public static void shadowBind(FxOut out, double x, double y, double z, double h) {
        Element e = Element.DARK;
        placed(out, e, SIGIL, x, y + 0.04, z, 2.0, 30);
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, 2.8, 14);
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            double fx = x + Math.cos(a) * 2.4, fz = z + Math.sin(a) * 2.4;
            double tx = x + Math.cos(a) * 0.3, ty = y + h * 0.55, tz = z + Math.sin(a) * 0.3;
            line(out, e, SPARK, fx, y + 0.05, fz, tx, ty, tz, 0.2);
            placed(out, e, PILLAR, x + Math.cos(a) * 1.2, y + h * 0.4, z + Math.sin(a) * 1.2, h * 0.45, 22);
        }
        for (int j = 0; j < 3; j++) {
            double ry = y + h * (0.25 + j * 0.3);
            ring(out, e, WISP, x, ry, z, 0.9, 6, -0.04, 0);
        }
        ring(out, e, FLAME, x, y + 0.1, z, 1.3, 12, -0.03, 0.06);
        placed(out, e, CORE, x, y + h * 0.55, z, 0.9, 12);
        placed(out, e, BURST, x, y + h * 0.55, z, 1.5, 8);
        spray(out, e, CLOUD, x, y + 0.3, z, 8, 0.8, 0.03, 0.01);
        spray(out, e, MOTE, x, y + h * 0.5, z, 10, 0.5, 0.08, 0.03);
    }

    // ---------------------------------------------------------------- 爆発・風

    /** ブラスト: 紋章の上で閃光が膨らみ、爆風の輪と火花・煙が四方へ飛ぶ */
    public static void blast(FxOut out, double x, double y, double z, double r) {
        Element e = Element.EXPLOSION;
        placed(out, e, SIGIL, x, y + 0.04, z, r * 0.7, 14);
        placed(out, e, CORE, x, y + 0.9, z, r * 0.9, 6);
        placed(out, e, BURST, x, y + 0.9, z, r * 1.6, 10);
        placed(out, e, SHOCKWAVE, x, y + 0.06, z, r * 2.2, 14);
        placed(out, e, SHOCKWAVE, x, y + 0.1, z, r * 1.2, 10);
        spray(out, e, SPARK, x, y + 0.9, z, 40, 0.3, 0.7, 0.05);
        spray(out, e, MOTE, x, y + 0.9, z, 30, 0.4, 0.5, 0.08);
        ring(out, e, FLAME, x, y + 0.15, z, r * 0.3, 14, 0.25, 0.1);
        spray(out, e, CLOUD, x, y + 0.8, z, 12, 0.8, 0.12, 0.03);
        spray(out, e, TWINKLE, x, y + 0.9, z, 10, 0.5, 0.2, 0.02);
    }

    /** ゲイル: 足元から渦を巻く風が昇り、輪が広がって突風が外へ吹き抜ける */
    public static void gale(FxOut out, double x, double y, double z, double r, double h) {
        Element e = Element.WIND;
        placed(out, e, SIGIL, x, y + 0.04, z, r * 0.6, 20);
        placed(out, e, SHOCKWAVE, x, y + 0.06, z, r * 2.0, 14);
        placed(out, e, BURST, x, y + 0.6, z, r * 1.0, 8);
        spiral(out, e, WISP, x, y, z, h, 3, 12, r * 0.8, r * 0.3, 2.0, 0.02);
        for (int i = 0; i < 14; i++) {
            out.emit(e, STREAK, x + rnd(r * 0.5), y + RND.nextDouble() * h * 0.6, z + rnd(r * 0.5), 0, 0.5 + RND.nextDouble() * 0.3, 0);
        }
        ring(out, e, MOTE, x, y + 0.3, z, r * 0.3, 20, 0.3, 0.06);
        ring(out, e, SPARK, x, y + 0.5, z, r * 0.3, 14, 0.25, 0.1);
        spray(out, e, CLOUD, x, y + 0.5, z, 8, 0.6, 0.08, 0.04);
    }

    /** テイルウィンド: 紋章から風が体を巻いて昇り、足元に風の輪が残る */
    public static void tailwind(FxOut out, double x, double y, double z, double h) {
        Element e = Element.WIND;
        placed(out, e, SIGIL, x, y + 0.04, z, 1.6, 26);
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, 2.6, 16);
        spiral(out, e, WISP, x, y, z, h * 1.2, 3, 14, 0.9, 0.5, 2.5, 0.02);
        spiral(out, e, STREAK, x, y, z, h, 2, 8, 0.8, 0.6, 1.5, 0.05);
        ring(out, e, MOTE, x, y + 0.2, z, 0.8, 16, 0.12, 0.08);
        for (int i = 0; i < 8; i++) {
            out.emit(e, TWINKLE, x + rnd(0.7), y + RND.nextDouble() * h, z + rnd(0.7), 0, 0.03, 0);
        }
        spray(out, e, CLOUD, x, y + 0.3, z, 5, 0.6, 0.05, 0.02);
    }

    // ---------------------------------------------------------------- 時間

    /** 時間停止: 大きな紋章と衝撃波が広がり、止まった光の粒が空間に残る */
    public static void timeStop(FxOut out, double x, double y, double z, double r) {
        Element e = Element.TIME;
        placed(out, e, SIGIL, x, y + 0.04, z, r * 0.8, 60);
        placed(out, e, SHOCKWAVE, x, y + 0.06, z, r, 16);
        placed(out, e, BURST, x, y + 1.0, z, 2.2, 10);
        ring(out, e, WISP, x, y + 1.0, z, 1.0, 24, r * 0.05, 0);
        for (int i = 0; i < 60; i++) {
            double a = RND.nextDouble() * Math.PI * 2, d = Math.sqrt(RND.nextDouble()) * r;
            out.emit(e, TWINKLE, x + Math.cos(a) * d, y + RND.nextDouble() * 3, z + Math.sin(a) * d, 0, 0, 0);
        }
    }

    /** 時戻し: 戻る前の場所から戻った場所へ光の筋が走り、螺旋が逆向きに降りる */
    public static void timeRewind(FxOut out, double ax, double ay, double az, double bx, double by, double bz, double h) {
        Element e = Element.TIME;
        line(out, e, TWINKLE, ax, ay + h * 0.5, az, bx, by + h * 0.5, bz, 0.5);
        placed(out, e, BURST, ax, ay + h * 0.5, az, 1.2, 8);
        placed(out, e, SIGIL, bx, by + 0.04, bz, 1.6, 24);
        placed(out, e, SHOCKWAVE, bx, by + 0.05, bz, 2.4, 14);
        spiral(out, e, MOTE, bx, by, bz, h * 1.2, 3, 12, 0.9, 0.5, -2.0, -0.04);
    }

    // ---------------------------------------------------------------- ブラックホール

    /** 続く間（毎 tick）: 地面の物質が渦を巻いて吸い上げられる。(x, y, z) は中心、floor は地面の高さ */
    public static void blackHole(FxOut out, long age, int duration, double x, double y, double z, double floor, double r) {
        Element e = Element.GRAVITY;
        if (age == 1) {
            placed(out, e, SHOCKWAVE, x, floor + 0.05, z, r, 16);
            spray(out, e, TWINKLE, x, y, z, 24, 0.2, 0.45, 0);
        }
        if (duration - age <= BlackHoleRules.COLLAPSE_TICKS) return;
        if (age % 20 == 10) placed(out, e, SHOCKWAVE, x, floor + 0.05, z, r * 0.7, 14);
        for (int i = 0; i < 4; i++) {
            double a = RND.nextDouble() * Math.PI * 2, d = r * (0.5 + RND.nextDouble() * 0.5);
            double c = Math.cos(a), s = Math.sin(a), py = floor + 0.2 + RND.nextDouble() * 0.6;
            // 回り込みながら中心へ
            out.emit(e, i < 2 ? STREAK : WISP, x + c * d, py, z + s * d,
                    -c * d * 0.07 - s * 0.22, (y - py) * 0.07, -s * d * 0.07 + c * 0.22);
        }
        double a = RND.nextDouble() * Math.PI * 2, d = BlackHoleRules.DISK_OUTER;
        out.emit(e, TWINKLE, x + Math.cos(a) * d, y + rnd(0.5), z + Math.sin(a) * d,
                -Math.cos(a) * 0.25 - Math.sin(a) * 0.2, 0, -Math.sin(a) * 0.25 + Math.cos(a) * 0.2);
    }

    /** 蒸発して消える瞬間: 白い閃光と、水平に広がる衝撃波 */
    public static void blackHoleBurst(FxOut out, double x, double y, double z, double floor) {
        Element e = Element.GRAVITY;
        double r = BlackHoleRules.BURST_RADIUS;
        placed(out, e, CORE, x, y, z, 2.6, 10);
        placed(out, e, BURST, x, y, z, r * 0.9, 14);
        placed(out, e, SHOCKWAVE, x, y, z, r * 1.4, 18);
        placed(out, e, SHOCKWAVE, x, floor + 0.05, z, r, 16);
        ring(out, e, STREAK, x, y, z, 0.3, 36, 0.6, 0);
        spray(out, e, TWINKLE, x, y, z, 60, 0.3, 0.7, 0);
    }

    // ---------------------------------------------------------------- 展開型の領域

    /** 領域の天蓋に浮かぶ紋章の高さ */
    private static final double FIELD_SKY = 7.0;
    /** 消える前の、縁が中心へ閉じていく時間（tick） */
    private static final int FIELD_CLOSING = 20;

    /** 領域を張った瞬間: 足元と上空の大きな紋章（領域が消えるまで残る）、中心の光柱と広がる衝撃波 */
    public static void fieldOpen(FxOut out, Element e, double x, double y, double z, double r, int duration) {
        placed(out, e, SIGIL, x, y + 0.04, z, r, duration);
        placed(out, e, SIGIL, x, y + FIELD_SKY, z, r * 0.6, duration);
        placed(out, e, SHOCKWAVE, x, y + 0.08, z, r * 1.2, 18);
        placed(out, e, SHOCKWAVE, x, y + FIELD_SKY, z, r, 24);
        placed(out, e, BURST, x, y + 1.2, z, 3.0, 12);
        column(out, e, x, y, z, FIELD_SKY, 1.4, 18);
        ring(out, e, STREAK, x, y + 0.1, z, r, 48, 0, 0.3);
        ring(out, e, CLOUD, x, y + 0.3, z, 1.0, 24, r * 0.05, 0);
        spray(out, e, TWINKLE, x, y + 1.5, z, 30, 0.5, 0.5, 0.05);
    }

    /** 領域が続く間（毎 tick）: 開幕の柱の連鎖、縁と内側の回る輪、中心の脈動、属性ごとの景色、閉じる演出 */
    public static void field(FxOut out, Element e, long age, int duration, double x, double y, double z, double r) {
        // 開幕: 縁に沿って柱が順に立ち上がる（両側から同時に回る）
        if (age >= 1 && age <= 12) {
            for (int k = 0; k < 2; k++) {
                double a = Math.PI * k + Math.PI * age / 12;
                double px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
                column(out, e, px, y, pz, 4.0, 0.9, 14);
                spray(out, e, SPARK, px, y + 0.3, pz, 4, 0.2, 0.2, 0.1);
            }
        }
        long left = duration - age;
        if (left <= 1) {
            // 最後の瞬間: 紋章がはじけて消える
            placed(out, e, BURST, x, y + 1.2, z, 4.0, 12);
            placed(out, e, SHOCKWAVE, x, y + 0.08, z, r * 1.3, 16);
            spray(out, e, TWINKLE, x, y + 1.5, z, 40, 1.0, 0.7, 0.05);
            return;
        }
        if (left <= FIELD_CLOSING) {
            // 閉じる: 輪が中心へ縮む
            if (left % 2 == 0) ring(out, e, TWINKLE, x, y + 0.4, z, r * left / FIELD_CLOSING, 24, -0.05, 0.03);
            return;
        }
        if (age % 10 == 0) {
            placed(out, e, SHOCKWAVE, x, y + 0.06, z, r, 14);
            double phase = age * 0.01;
            for (int i = 0; i < 8; i++) {
                double a = phase + Math.PI * 2 * i / 8;
                placed(out, e, PILLAR, x + Math.cos(a) * r, y + 1.4, z + Math.sin(a) * r, 1.4, 12);
            }
        }
        // 中心の脈動
        if (age % 40 == 20) {
            column(out, e, x, y, z, FIELD_SKY, 0.9, 12);
            placed(out, e, SHOCKWAVE, x, y + 0.1, z, r * 0.5, 14);
        }
        fieldElement(out, e, age, x, y, z, r);
        if (age % 2 != 0) return;
        // 内側で逆向きに回る 2 本の光の弧
        for (int k = 0; k < 2; k++) {
            double a = (k == 0 ? age : -age) * 0.09 + Math.PI * k;
            double d = r * (k == 0 ? 0.72 : 0.45);
            out.emit(e, TWINKLE, x + Math.cos(a) * d, y + 0.15, z + Math.sin(a) * d, 0, 0, 0);
        }
        for (int i = 0; i < 3; i++) {
            double a = RND.nextDouble() * Math.PI * 2, c = Math.cos(a), s = Math.sin(a);
            out.emit(e, WISP, x + c * r, y + 0.2 + RND.nextDouble() * 2.5, z + s * r, -s * 0.2, 0.01, c * 0.2);
            double up = RND.nextDouble() * Math.PI / 2;
            out.emit(e, TWINKLE, x + c * Math.cos(up) * r, y + Math.sin(up) * r, z + s * Math.cos(up) * r, 0, 0, 0);
            double d = Math.sqrt(RND.nextDouble()) * r;
            out.emit(e, i == 0 ? FLAME : MOTE, x + c * d, y + 0.2, z + s * d, 0, 0.07, 0);
        }
    }

    /** 領域の中の属性ごとの景色 */
    private static void fieldElement(FxOut out, Element e, long age, double x, double y, double z, double r) {
        double a = RND.nextDouble() * Math.PI * 2, d = Math.sqrt(RND.nextDouble()) * r;
        double px = x + Math.cos(a) * d, pz = z + Math.sin(a) * d;
        switch (e) {
            case FIRE -> {
                // あちこちから火柱が噴き、熱で煙と火の粉が昇る
                if (age % 6 == 0) {
                    column(out, e, px, y, pz, 2.5 + RND.nextDouble() * 1.5, 0.7, 10);
                    placed(out, e, SHOCKWAVE, px, y + 0.05, pz, 1.4, 10);
                    spray(out, e, SPARK, px, y + 0.4, pz, 6, 0.2, 0.25, 0.15);
                }
                if (age % 8 == 0) out.emit(e, CLOUD, px, y + 0.5, pz, 0, 0.08, 0);
                for (int i = 0; i < 2; i++) out.emit(e, FLAME, x + rnd(r * 0.7), y + 0.1, z + rnd(r * 0.7), 0, 0.05, 0);
            }
            case WATER -> {
                // 雨が降り、地面に波紋が広がり、縁を波が回る
                for (int i = 0; i < 4; i++) out.emit(e, MOTE, x + rnd(r * 0.7), y + 4 + RND.nextDouble() * 2, z + rnd(r * 0.7), 0, -0.35, 0);
                if (age % 4 == 0) placed(out, e, SHOCKWAVE, px, y + 0.05, pz, 1.2, 12);
                for (int k = 0; k < 3; k++) {
                    double w = age * 0.12 + Math.PI * 2 * k / 3;
                    out.emit(e, FLAME, x + Math.cos(w) * r * 0.9, y + 0.3, z + Math.sin(w) * r * 0.9, -Math.sin(w) * 0.15, 0.12, Math.cos(w) * 0.15);
                }
                if (age % 3 == 0) out.emit(e, SPARK, px, y + 0.2, pz, 0, 0.03, 0);
            }
            case LIGHTNING -> {
                // 天蓋の紋章からジグザグの雷が落ち、地面を放電が走る
                if (age % 7 == 0) {
                    double bx = x + rnd(r * 0.3), by = y + FIELD_SKY, bz = z + rnd(r * 0.3);
                    for (int i = 1; i <= 4; i++) {
                        double t = i / 4.0, jag = i < 4 ? 0.8 : 0;
                        double nx = x + rnd(r * 0.3) * (1 - t) + (px - x) * t + rnd(jag);
                        double ny = y + FIELD_SKY * (1 - t);
                        double nz = z + rnd(r * 0.3) * (1 - t) + (pz - z) * t + rnd(jag);
                        line(out, e, SPARK, bx, by, bz, nx, ny, nz, 0.6);
                        bx = nx;
                        by = ny;
                        bz = nz;
                    }
                    placed(out, e, BURST, px, y + 0.4, pz, 1.3, 6);
                    ring(out, e, STREAK, px, y + 0.1, pz, 0.3, 6, 0.25, 0.02);
                }
                if (age % 2 == 0) out.emit(e, FLAME, x + rnd(r * 0.7), y + 0.2, z + rnd(r * 0.7), 0, 0, 0);
            }
            case NATURE -> {
                // 蔓の柱が生え、葉と花びらが舞い降りる
                if (age % 8 == 0) {
                    column(out, e, px, y, pz, 1.5 + RND.nextDouble() * 1.5, 0.6, 30);
                    placed(out, e, SIGIL, px, y + 0.05, pz, 0.9, 30);
                }
                for (int i = 0; i < 2; i++) {
                    out.emit(e, i == 0 ? MOTE : SPARK, x + rnd(r * 0.7), y + 3 + RND.nextDouble() * 2, z + rnd(r * 0.7), rnd(0.05), -0.03, rnd(0.05));
                }
            }
            case LIGHT -> {
                // 天から光の筋が差し、羽根が降り、光の粒が浮かぶ
                if (age % 10 == 5) {
                    column(out, e, px, y, pz, FIELD_SKY, 0.5, 20);
                    placed(out, e, SHOCKWAVE, px, y + 0.05, pz, 1.2, 14);
                }
                if (age % 4 == 0) out.emit(e, FLAME, x + rnd(r * 0.7), y + 4 + RND.nextDouble() * 2, z + rnd(r * 0.7), rnd(0.03), -0.02, rnd(0.03));
                out.emit(e, MOTE, px, y + 0.2, pz, 0, 0.05, 0);
            }
            case DARK -> {
                // 影の触手が這い出し、低い霧が漂い、縁から中心へ吸い込まれる
                if (age % 3 == 0) {
                    out.emit(e, FLAME, px, y + 0.2, pz, 0, 0.04, 0);
                    out.emit(e, CLOUD, x + rnd(r * 0.7), y + 0.3, z + rnd(r * 0.7), rnd(0.03), 0, rnd(0.03));
                }
                if (age % 12 == 0) column(out, e, px, y, pz, 3.0, 0.6, 18);
                for (int i = 0; i < 2; i++) {
                    double w = RND.nextDouble() * Math.PI * 2, c = Math.cos(w), s = Math.sin(w);
                    out.emit(e, MOTE, x + c * r, y + 0.5 + RND.nextDouble() * 2, z + s * r, -c * 0.4, 0, -s * 0.4);
                }
            }
            case EXPLOSION -> {
                // 地面に起爆の紋章が明滅し、火の粉が噴き上がる
                if (age % 5 == 0) {
                    placed(out, e, SIGIL, px, y + 0.05, pz, 1.1, 10);
                    spray(out, e, SPARK, px, y + 0.3, pz, 5, 0.2, 0.15, 0.2);
                }
                if (age % 6 == 0) out.emit(e, CLOUD, x + rnd(r * 0.7), y + 0.5, z + rnd(r * 0.7), 0, 0.06, 0);
                out.emit(e, MOTE, x + rnd(r * 0.7), y + 0.2, z + rnd(r * 0.7), 0, 0.2, 0);
            }
            case WIND -> {
                // 中心に上へ広がる竜巻、外側を風が吹き抜ける
                for (int k = 0; k < 4; k++) {
                    double h = ((age * 0.2 + k * FIELD_SKY / 4) % FIELD_SKY);
                    double w = age * 0.45 + k * Math.PI / 2, tr = 0.6 + h * 0.4;
                    out.emit(e, k % 2 == 0 ? WISP : MOTE, x + Math.cos(w) * tr, y + h, z + Math.sin(w) * tr,
                            -Math.sin(w) * 0.2, 0.05, Math.cos(w) * 0.2);
                }
                if (age % 3 == 0) out.emit(e, STREAK, px, y + 0.3, pz, -Math.sin(a) * 0.5, 0.1, Math.cos(a) * 0.5);
            }
            case TIME -> {
                // 足元の大時計: 12 の目盛りと、回る長針・短針。針は 1 秒ごとに刻む
                if (age % 20 == 0) {
                    for (int i = 0; i < 12; i++) {
                        double w = Math.PI * 2 * i / 12;
                        placed(out, e, CORE, x + Math.cos(w) * r * 0.85, y + 0.3, z + Math.sin(w) * r * 0.85, i % 3 == 0 ? 0.5 : 0.3, 18);
                    }
                    placed(out, e, SHOCKWAVE, x, y + 0.12, z, r * 0.85, 10);
                }
                if (age % 4 == 0) {
                    double longHand = Math.PI * 2 * (age / 4 * 4) / 80.0, shortHand = longHand / 12 - Math.PI / 2;
                    line(out, e, TWINKLE, x, y + 0.2, z, x + Math.cos(longHand) * r * 0.75, y + 0.2, z + Math.sin(longHand) * r * 0.75, 0.9);
                    line(out, e, TWINKLE, x, y + 0.2, z, x + Math.cos(shortHand) * r * 0.45, y + 0.2, z + Math.sin(shortHand) * r * 0.45, 0.9);
                }
                if (age % 3 == 0) out.emit(e, MOTE, px, y + 0.5 + RND.nextDouble() * 3, pz, 0, 0, 0);
            }
            case GRAVITY -> {
                // 中心の黒い核へ渦を巻いて吸い込まれ、上からは重圧の筋が降り注ぐ
                if (age % 10 == 0) {
                    placed(out, e, CORE, x, y + 2.5, z, 1.8, 14);
                    placed(out, e, SHOCKWAVE, x, y + 2.5, z, 2.4, 12);
                }
                for (int k = 0; k < 3; k++) {
                    double w = age * 0.1 + Math.PI * 2 * k / 3, tr = r * (1 - (age % 30) / 30.0);
                    out.emit(e, WISP, x + Math.cos(w) * tr, y + 0.3, z + Math.sin(w) * tr,
                            -Math.sin(w) * 0.15 - Math.cos(w) * 0.1, 0.02, Math.cos(w) * 0.15 - Math.sin(w) * 0.1);
                }
                for (int i = 0; i < 2; i++) out.emit(e, STREAK, x + rnd(r * 0.7), y + 4, z + rnd(r * 0.7), 0, -0.6, 0);
                if (age % 8 == 0) placed(out, e, SHOCKWAVE, px, y + 0.05, pz, 1.2, 10);
            }
        }
    }

    // ---------------------------------------------------------------- 汎用（属性の絵を使い回す）

    /** 地点の一撃: 閃光・衝撃波・柱 */
    public static void artStrike(FxOut out, Element e, double x, double y, double z, double r) {
        // 範囲の狭い魔法でも見えるよう、見た目の大きさには下限を付ける
        double v = Math.max(r, 2.4);
        placed(out, e, SIGIL, x, y + 0.04, z, v * 0.7, 20);
        placed(out, e, CORE, x, y + 0.8, z, v * 0.35, 8);
        placed(out, e, BURST, x, y + 0.8, z, v * 0.7, 11);
        placed(out, e, SHOCKWAVE, x, y + 0.05, z, v, 14);
        column(out, e, x, y, z, v, Math.min(1.2, v * 0.3), 14);
        spray(out, e, SPARK, x, y + 0.5, z, (int) (v * 8), 0.3, 0.35, 0.1);
        spray(out, e, FLAME, x, y + 0.4, z, (int) (v * 4), r * 0.3, 0.1, 0.05);
    }

    /** 残る陣（毎 tick） */
    public static void artZone(FxOut out, Element e, long now, double x, double y, double z, double r) {
        if (now % 10 == 0) placed(out, e, SHOCKWAVE, x, y + 0.04, z, r, 12);
        if (now % 2 == 0) {
            double a = RND.nextDouble() * Math.PI * 2, d = Math.sqrt(RND.nextDouble()) * r;
            out.emit(e, MOTE, x + Math.cos(a) * d, y + 0.2, z + Math.sin(a) * d, 0, 0.06, 0);
            out.emit(e, WISP, x + Math.cos(a) * r, y + 0.4, z + Math.sin(a) * r, -Math.sin(a) * 0.15, 0.02, Math.cos(a) * 0.15);
        }
    }

    /** 直線（槍・連鎖・突進） */
    public static void artBeam(FxOut out, Element e, double ax, double ay, double az, double bx, double by, double bz) {
        // 一瞬で消えないよう、少し残る光の玉を芯にする
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        int n = Math.max(1, (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) / 0.45));
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            placed(out, e, CORE, ax + dx * t, ay + dy * t, az + dz * t, 0.28, 12);
        }
        line(out, e, SPARK, ax, ay, az, bx, by, bz, 0.25);
        line(out, e, TWINKLE, ax, ay, az, bx, by, bz, 0.9);
        placed(out, e, BURST, bx, by, bz, 1.5, 10);
        spray(out, e, SPARK, bx, by, bz, 10, 0.2, 0.25, 0.05);
    }

    /** 前方の扇形 */
    public static void artCone(FxOut out, Element e, double x, double y, double z, double dx, double dy, double dz, double range) {
        // 手元の粒はカメラの近くで薄くなるので、先の方にも光を置いて届く範囲を見せる
        for (int k = 1; k <= 3; k++) {
            double d = range * k / 3.5;
            placed(out, e, BURST, x + dx * d, y + dy * d, z + dz * d, 0.6 + 0.5 * k, 8 + 2 * k);
        }
        for (int i = 0; i < 70; i++) {
            double s = range / 14.0 * (0.5 + RND.nextDouble() * 0.8);
            out.emit(e, i % 2 == 0 ? FLAME : SPARK, x, y, z, (dx + rnd(0.45)) * s, (dy + rnd(0.2)) * s, (dz + rnd(0.45)) * s);
        }
    }

    /** 自己強化・召喚: 体を巻く螺旋 */
    public static void artAura(FxOut out, Element e, double x, double y, double z, double h) {
        placed(out, e, SIGIL, x, y + 0.04, z, 1.6, 26);
        placed(out, e, SHOCKWAVE, x, y + 0.04, z, 3.0, 16);
        spiral(out, e, MOTE, x, y, z, h, 3, 14, 1.2, 0.8, 1.2, 0.04);
        ring(out, e, FLAME, x, y + 0.1, z, 1.2, 12, 0.08, 0.06);
        spray(out, e, TWINKLE, x, y + h * 0.6, z, 14, 0.8, 0.12, 0.03);
    }
}
