package com.arcanelegacy.fx;

import com.arcanelegacy.spell.ArtSpell;
import com.arcanelegacy.spell.Element;
import com.arcanelegacy.spell.Spell;

import java.util.Random;

import static com.arcanelegacy.fx.FxSprite.*;

/**
 * 汎用の発動処理で動くスペルの、効果どおりの演出（MC 非依存）。各ローダーの ArtCaster・Summons から呼ぶ。
 * 専用の絵が無いスペルは {@link SpellFx} の汎用の演出になる。展開型の領域・重圧・ブラックホールはここを通らない。
 */
public final class ArtFx {
    private static final Random RND = new Random();
    private static final double TAU = Math.PI * 2;

    /** 隕石が落ちてくるまでの時間（tick）。ダメージもこの時に入る */
    public static final int METEOR_FALL_TICKS = 16;

    private ArtFx() {}

    // ---------------------------------------------------------------- 小道具

    private static double rnd(double spread) {
        return (RND.nextDouble() * 2 - 1) * spread;
    }

    private static void put(FxOut out, Element e, FxSprite s, double x, double y, double z, double size, int life) {
        out.emit(e, s, x, y, z, size, life, 0);
    }

    private static void spray(FxOut out, Element e, FxSprite s, double x, double y, double z, int n, double offset, double speed) {
        for (int i = 0; i < n; i++) {
            double vx = RND.nextGaussian(), vy = RND.nextGaussian(), vz = RND.nextGaussian();
            double sp = speed * (0.5 + RND.nextDouble() * 0.5) / Math.max(1e-3, Math.sqrt(vx * vx + vy * vy + vz * vz));
            out.emit(e, s, x + rnd(offset), y + rnd(offset), z + rnd(offset), vx * sp, vy * sp, vz * sp);
        }
    }

    private static void ring(FxOut out, Element e, FxSprite s, double x, double y, double z, double r, int n,
                             double outSpeed, double up) {
        for (int i = 0; i < n; i++) {
            double a = TAU * i / n, c = Math.cos(a), si = Math.sin(a);
            out.emit(e, s, x + c * r, y, z + si * r, c * outSpeed, up, si * outSpeed);
        }
    }

    private static void line(FxOut out, Element e, FxSprite s, double ax, double ay, double az,
                             double bx, double by, double bz, double step) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        int n = Math.max(1, (int) (Math.sqrt(dx * dx + dy * dy + dz * dz) / step));
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            out.emit(e, s, ax + dx * t, ay + dy * t, az + dz * t, 0, 0, 0);
        }
    }

    /** 折れ曲がる稲妻 */
    private static void bolt(FxOut out, Element e, double ax, double ay, double az, double bx, double by, double bz, double jag) {
        double px = ax, py = ay, pz = az;
        for (int i = 1; i <= 6; i++) {
            double t = i / 6.0, j = i < 6 ? jag : 0;
            double nx = ax + (bx - ax) * t + rnd(j), ny = ay + (by - ay) * t + rnd(j * 0.5), nz = az + (bz - az) * t + rnd(j);
            line(out, e, MOTE, px, py, pz, nx, ny, nz, 0.2);
            line(out, e, SPARK, px, py, pz, nx, ny, nz, 0.45);
            px = nx;
            py = ny;
            pz = nz;
        }
    }

    /** 進行方向に直交する2軸 {右x, 右z, 上x, 上y, 上z}（d は単位ベクトル） */
    private static double[] frame(double dx, double dy, double dz) {
        double len = Math.hypot(dx, dz);
        double rx = len < 1e-4 ? 1 : -dz / len, rz = len < 1e-4 ? 0 : dx / len;
        return new double[]{rx, rz, -rz * dy, rz * dx - rx * dz, rx * dy};
    }

    // ---------------------------------------------------------------- 発動した瞬間

    /** 自己強化 */
    public static void self(FxOut out, Spell spell, double x, double y, double z, double h) {
        Flair.play(out, spell.name(), x, y, z);
        Element e = spell.element();
        switch (spell.name()) {
            case "purify" -> {
                // 上から清水が体を洗い流し、足元から汚れが外へ流れ出る
                for (int i = 0; i < 60; i++) {
                    out.emit(e, i % 3 == 0 ? SPARK : MOTE, x + rnd(0.6), y + h * 0.6 + RND.nextDouble() * 1.8, z + rnd(0.6), 0, -0.12, 0);
                }
                ring(out, e, FLAME, x, y + 0.1, z, 0.4, 16, 0.22, 0.08);
                ring(out, Element.DARK, CLOUD, x, y + 0.2, z, 0.5, 8, 0.12, 0.01);
                put(out, e, SHOCKWAVE, x, y + 0.05, z, 3.2, 18);
                put(out, Element.LIGHT, BURST, x, y + h * 0.6, z, 1.6, 10);
                spray(out, Element.LIGHT, TWINKLE, x, y + h * 0.6, z, 14, 0.5, 0.08);
            }
            case "overcharge" -> {
                // 空から自分に落雷して帯電する
                bolt(out, e, x + rnd(1), y + 9, z + rnd(1), x, y + h * 0.7, z, 0.6);
                put(out, e, CORE, x, y + h * 0.6, z, 1.2, 6);
                put(out, e, SHOCKWAVE, x, y + 0.05, z, 3.0, 12);
                for (int i = 0; i < 6; i++) {
                    double a = TAU * i / 6;
                    bolt(out, e, x, y + h * 0.5, z, x + Math.cos(a) * 1.8, y + 0.1, z + Math.sin(a) * 1.8, 0.25);
                }
                spray(out, e, SPARK, x, y + h * 0.5, z, 24, 0.3, 0.35);
            }
            case "bark_skin" -> {
                // 足元から樹皮の板が組み上がる
                put(out, e, SIGIL, x, y + 0.04, z, 1.6, 30);
                for (int k = 0; k < 8; k++) {
                    double a = TAU * k / 8;
                    put(out, e, PILLAR, x + Math.cos(a) * 0.65, y + h * 0.45, z + Math.sin(a) * 0.65, h * 0.5, 22 + k);
                }
                for (int j = 0; j < 5; j++) ring(out, e, MOTE, x, y + h * j / 4.0, z, 0.6, 14, 0, 0);
                spray(out, e, SPARK, x, y + h, z, 16, 0.5, 0.1);
            }
            case "weightless" -> {
                // 重さが抜けて、まわりの粒がふわりと浮き上がる
                put(out, e, SHOCKWAVE, x, y + 0.05, z, 3.4, 18);
                for (int i = 0; i < 50; i++) {
                    out.emit(e, i % 4 == 0 ? TWINKLE : MOTE, x + rnd(1.4), y + RND.nextDouble() * 0.5, z + rnd(1.4), 0, 0.08 + RND.nextDouble() * 0.12, 0);
                }
                for (int j = 0; j < 3; j++) ring(out, e, WISP, x, y + 0.2 + j * 0.4, z, 0.9 - j * 0.15, 8, 0, 0.1);
            }
            case "clock_up" -> {
                ring(out, e, WISP, x, y + h * 0.5, z, 1.0, 16, 0.12, 0);
                for (int i = 0; i < 30; i++) {
                    out.emit(e, STREAK, x + rnd(0.8), y + RND.nextDouble() * h, z + rnd(0.8), 0, 0.3, 0);
                }
                put(out, e, BURST, x, y + h * 0.6, z, 1.4, 8);
            }
            default -> SpellFx.artAura(out, e, x, y, z, h);
        }
    }

    /** 前方の扇形。(x, y, z) は目の前、d は視線 */
    public static void cone(FxOut out, Spell spell, double x, double y, double z, double dx, double dy, double dz, double range) {
        Flair.play(out, spell.name(), x + dx, y + dy, z + dz);
        Element e = spell.element();
        double[] f = frame(dx, dy, dz);
        switch (spell.name()) {
            case "flame_wave" -> {
                // 扇形の炎の壁が何重にもなって広がる
                for (int k = 1; k <= 5; k++) {
                    double d = range * k / 5.0;
                    for (int i = -6; i <= 6; i++) {
                        double a = i * 0.12, side = Math.sin(a) * d, ahead = Math.cos(a) * d;
                        double px = x + dx * ahead + f[0] * side, py = y + dy * ahead - 0.4, pz = z + dz * ahead + f[1] * side;
                        out.emit(e, FLAME, px + rnd(0.2), py + rnd(0.3), pz + rnd(0.2), dx * 0.12, 0.03 + k * 0.008, dz * 0.12);
                        if ((i + k) % 3 == 0) out.emit(e, SPARK, px, py, pz, dx * 0.3, rnd(0.05) + 0.05, dz * 0.3);
                    }
                    if (k % 2 == 1) put(out, e, BURST, x + dx * d, y + dy * d - 0.3, z + dz * d, 0.5 + k * 0.4, 7 + k);
                }
                for (int i = 0; i < 40; i++) {
                    double s = range / 12.0 * (0.4 + RND.nextDouble() * 0.7);
                    out.emit(e, i % 5 == 0 ? CLOUD : FLAME, x, y, z, (dx + rnd(0.5)) * s, (dy + rnd(0.15)) * s, (dz + rnd(0.5)) * s);
                }
            }
            case "repulsion" -> {
                // 斥力の輪が、広がりながら前へ何枚も飛ぶ
                for (int k = 1; k <= 5; k++) {
                    double d = range * k / 5.5, r = 0.35 + k * 0.4;
                    for (int i = 0; i < 20; i++) {
                        double a = TAU * i / 20, c = Math.cos(a) * r, s = Math.sin(a) * r;
                        double ox = f[0] * c + f[2] * s, oy = f[3] * s, oz = f[1] * c + f[4] * s;
                        out.emit(e, i % 2 == 0 ? MOTE : WISP, x + dx * d + ox, y + dy * d + oy, z + dz * d + oz,
                                dx * 0.45 + ox * 0.08, dy * 0.45 + oy * 0.08, dz * 0.45 + oz * 0.08);
                    }
                }
                put(out, e, BURST, x + dx * 1.5, y + dy * 1.5, z + dz * 1.5, 1.8, 7);
                put(out, e, SHOCKWAVE, x, y - 1.3, z, range * 1.2, 10);
            }
            default -> SpellFx.artCone(out, e, x, y, z, dx, dy, dz, range);
        }
    }

    /** 直線・連鎖・突進。a から b へ */
    public static void beam(FxOut out, Spell spell, double ax, double ay, double az, double bx, double by, double bz) {
        if (spell.name().equals("wind_blade")) Flair.beam(out, spell.element(), ax, ay, az, bx, by, bz);
        else Flair.play(out, spell.name(), bx, by, bz);
        if (spell.name().equals("chain_lightning")) Flair.play(out, "thunderbolt", bx, by - 1, bz);
        Element e = spell.element();
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double len = Math.max(1e-3, Math.sqrt(dx * dx + dy * dy + dz * dz));
        dx /= len;
        dy /= len;
        dz /= len;
        double[] f = frame(dx, dy, dz);
        switch (spell.name()) {
            case "chain_lightning" -> {
                bolt(out, e, ax, ay, az, bx, by, bz, 0.45);
                bolt(out, e, ax, ay, az, bx, by, bz, 0.8);
                put(out, e, CORE, bx, by, bz, 0.9, 8);
                put(out, e, BURST, bx, by, bz, 1.6, 9);
                spray(out, e, SPARK, bx, by, bz, 18, 0.3, 0.3);
            }
            case "lightning_step" -> {
                // 体が雷になって抜けた跡: 出発点と到着点の放電、間は稲妻
                bolt(out, e, ax, ay, az, bx, by, bz, 0.5);
                bolt(out, e, ax, ay - 0.6, az, bx, by - 0.6, bz, 0.4);
                bolt(out, e, ax, ay + 0.6, az, bx, by + 0.6, bz, 0.4);
                put(out, e, BURST, ax, ay, az, 1.8, 8);
                put(out, e, CORE, bx, by, bz, 1.4, 6);
                put(out, e, SHOCKWAVE, bx, by - 0.95, bz, 3.0, 12);
                spray(out, e, SPARK, bx, by, bz, 28, 0.3, 0.45);
                spray(out, e, CLOUD, ax, ay, az, 6, 0.4, 0.05);
            }
            case "air_dash" -> {
                // 通り道に風の輪と、後ろへ流れる筋
                for (double d = 0; d <= len; d += 1.8) {
                    for (int i = 0; i < 10; i++) {
                        double a = TAU * i / 10, c = Math.cos(a) * 0.8, s = Math.sin(a) * 0.8;
                        double ox = f[0] * c + f[2] * s, oy = f[3] * s, oz = f[1] * c + f[4] * s;
                        out.emit(e, WISP, ax + dx * d + ox, ay + dy * d + oy, az + dz * d + oz, ox * 0.08, oy * 0.08, oz * 0.08);
                    }
                }
                for (int i = 0; i < 40; i++) {
                    double d = RND.nextDouble() * len;
                    out.emit(e, i % 2 == 0 ? MOTE : SPARK, ax + dx * d + rnd(0.5), ay + dy * d + rnd(0.5), az + dz * d + rnd(0.5),
                            -dx * 0.25, -dy * 0.25, -dz * 0.25);
                }
                put(out, e, BURST, ax, ay, az, 1.6, 8);
                spray(out, e, CLOUD, ax, ay - 0.6, az, 8, 0.4, 0.1);
            }
            case "wind_blade" -> {
                // 三日月形の刃が何枚も直線上に並ぶ
                for (double d = 1.5; d <= len; d += 2.5) {
                    for (int i = -8; i <= 8; i++) {
                        double t = i / 8.0, side = t * 1.1, back = -t * t * 0.8;
                        out.emit(e, i % 2 == 0 ? WISP : SPARK,
                                ax + dx * (d + back) + f[0] * side, ay + dy * (d + back) + side * 0.3, az + dz * (d + back) + f[1] * side,
                                dx * 0.5, dy * 0.5, dz * 0.5);
                    }
                }
                line(out, e, TWINKLE, ax, ay, az, bx, by, bz, 0.8);
                put(out, e, BURST, bx, by, bz, 1.2, 8);
            }
            default -> SpellFx.artBeam(out, e, ax, ay, az, bx, by, bz);
        }
    }

    /** 地点の一撃。r は効果の半径 */
    public static void strike(FxOut out, Spell spell, double x, double y, double z, double r) {
        Flair.play(out, spell.name(), x, y, z);
        Element e = spell.element();
        switch (spell.name()) {
            case "meteor" -> {
                put(out, e, CORE, x, y + 1, z, r * 0.9, 10);
                put(out, e, BURST, x, y + 1, z, r * 1.8, 14);
                put(out, e, SHOCKWAVE, x, y + 0.05, z, r * 2.4, 18);
                put(out, e, SHOCKWAVE, x, y + 0.1, z, r * 1.4, 12);
                put(out, e, SIGIL, x, y + 0.04, z, r, 40);
                for (int i = 0; i < 6; i++) put(out, e, PUFF, x + rnd(r * 0.5), y + 0.8 + RND.nextDouble() * 2, z + rnd(r * 0.5), 1.8, 30);
                ring(out, e, FLAME, x, y + 0.2, z, 0.8, 36, 0.35, 0.04);
                for (int i = 0; i < 50; i++) {
                    double a = RND.nextDouble() * TAU, s = 0.1 + RND.nextDouble() * 0.3;
                    out.emit(e, i % 2 == 0 ? SPARK : MOTE, x, y + 0.4, z, Math.cos(a) * s, 0.2 + RND.nextDouble() * 0.4, Math.sin(a) * s);
                }
            }
            case "root_bind" -> {
                // 地面から根が伸び出して中心へ巻き付く
                put(out, e, SIGIL, x, y + 0.04, z, 2.2, 40);
                for (int k = 0; k < 7; k++) {
                    double a = TAU * k / 7;
                    double px = x + Math.cos(a) * 2.0, pz = z + Math.sin(a) * 2.0;
                    for (int i = 0; i <= 16; i++) {
                        double t = i / 16.0, d = 2.0 * (1 - t), b = a + t * 1.4;
                        out.emit(e, MOTE, x + Math.cos(b) * (d + 0.35), y + Math.sin(t * Math.PI * 0.6) * 1.2, z + Math.sin(b) * (d + 0.35), 0, 0, 0);
                    }
                    put(out, e, PILLAR, px, y + 0.4, pz, 0.6, 20 + k);
                }
                spray(out, e, CLOUD, x, y + 0.1, z, 8, 0.8, 0.04);
            }
            case "poison_spore" -> {
                // 胞子の袋がはじけ、毒の雲が範囲いっぱいに広がる
                put(out, e, BURST, x, y + 0.8, z, 1.6, 8);
                for (int i = 0; i < 40; i++) {
                    double a = RND.nextDouble() * TAU, s = RND.nextDouble() * r * 0.07;
                    out.emit(e, CLOUD, x, y + 0.4 + RND.nextDouble(), z, Math.cos(a) * s, 0.01, Math.sin(a) * s);
                }
                for (int i = 0; i < 80; i++) {
                    double a = RND.nextDouble() * TAU, s = RND.nextDouble() * r * 0.09;
                    out.emit(e, i % 2 == 0 ? MOTE : SPARK, x, y + 0.8, z, Math.cos(a) * s, rnd(0.08) + 0.04, Math.sin(a) * s);
                }
                put(out, e, SHOCKWAVE, x, y + 0.05, z, r * 2.0, 20);
            }
            case "time_decay" -> {
                // 時が一気に流れ、体が砂になって崩れ落ちる
                put(out, e, BURST, x, y + 1.0, z, 2.0, 10);
                ring(out, e, WISP, x, y + 1.0, z, 1.4, 18, -0.08, 0);
                for (int i = 0; i < 70; i++) {
                    out.emit(e, i % 4 == 0 ? TWINKLE : MOTE, x + rnd(0.5), y + 0.4 + RND.nextDouble() * 1.8, z + rnd(0.5), rnd(0.04), -0.06, rnd(0.04));
                }
                spray(out, Element.DARK, CLOUD, x, y + 0.6, z, 6, 0.5, 0.03);
                put(out, e, SHOCKWAVE, x, y + 0.05, z, 2.8, 16);
            }
            case "gravity_flip" -> {
                // 地面の物が一斉に空へ落ちる
                put(out, e, SHOCKWAVE, x, y + 0.05, z, r * 2.0, 14);
                put(out, e, SIGIL, x, y + 0.04, z, r, 24);
                put(out, e, SIGIL, x, y + 6, z, r, 24);
                for (int i = 0; i < 90; i++) {
                    double a = RND.nextDouble() * TAU, d = Math.sqrt(RND.nextDouble()) * r;
                    out.emit(e, i % 3 == 0 ? STREAK : MOTE, x + Math.cos(a) * d, y + RND.nextDouble(), z + Math.sin(a) * d, 0, 0.25 + RND.nextDouble() * 0.35, 0);
                }
                ring(out, e, WISP, x, y + 0.5, z, r, 20, -0.05, 0.3);
            }
            case "spark_bomb" -> {
                put(out, e, CORE, x, y + 0.8, z, 1.2, 4);
                put(out, e, BURST, x, y + 0.8, z, r * 1.4, 7);
                put(out, e, SHOCKWAVE, x, y + 0.05, z, r * 1.8, 8);
                spray(out, e, SPARK, x, y + 0.8, z, 34, 0.1, 0.6);
                spray(out, e, TWINKLE, x, y + 0.8, z, 10, 0.4, 0.2);
            }
            case "blast_mine", "cluster_blast" -> {
                SpellFx.blast(out, x, y, z, r);
                for (int i = 0; i < 3; i++) put(out, e, PUFF, x + rnd(r * 0.4), y + 0.8 + RND.nextDouble(), z + rnd(r * 0.4), 1.4, 22);
            }
            default -> SpellFx.artStrike(out, e, x, y, z, r);
        }
    }

    /** 落ちてくる隕石（毎 tick）。age は 0 から {@link #METEOR_FALL_TICKS} */
    public static void meteorFall(FxOut out, long age, double x, double y, double z, double r) {
        Element e = Element.FIRE;
        double left = 1 - Math.min(1, age / (double) METEOR_FALL_TICKS);
        double mx = x + left * 9, my = y + 0.8 + left * 22, mz = z + left * 5;
        put(out, e, CORE, mx, my, mz, 3.0, 2);
        put(out, e, BURST, mx, my, mz, 3.6, 3);
        for (int i = 0; i < 10; i++) {
            double t = RND.nextDouble() * 0.08;
            out.emit(e, i % 3 == 0 ? CLOUD : FLAME, mx + t * 9 * 1.5 + rnd(0.7), my + t * 22 * 1.5 + rnd(0.7), mz + t * 5 * 1.5 + rnd(0.7), rnd(0.03), 0.05, rnd(0.03));
        }
        spray(out, e, SPARK, mx, my, mz, 6, 0.6, 0.2);
        // 落ちる場所の予告
        if (age % 4 == 0) {
            put(out, e, SIGIL, x, y + 0.04, z, r * 0.9, 6);
            ring(out, e, MOTE, x, y + 0.15, z, r * (0.3 + left), 24, 0, 0.02);
        }
    }

    // ---------------------------------------------------------------- 残る陣・仕掛け

    /** 陣・仕掛け（毎 tick）。r は効果の半径 */
    public static void zone(FxOut out, Spell spell, long now, long age, double x, double y, double z, double r) {
        if (age == 1 && (spell.name().equals("healing_rain") || spell.name().equals("tornado") || spell.name().equals("stasis_field"))) {
            Flair.play(out, spell.name(), x, y, z);
        }
        Element e = spell.element();
        double a = RND.nextDouble() * TAU, d = Math.sqrt(RND.nextDouble()) * r;
        double px = x + Math.cos(a) * d, pz = z + Math.sin(a) * d;
        switch (spell.name()) {
            case "healing_rain" -> {
                // 雨雲から癒しの雨が降り、地面で波紋と光が立つ
                if (age % 4 == 0) out.emit(e, CLOUD, px, y + 5.5, pz, rnd(0.02), 0, rnd(0.02));
                for (int i = 0; i < 5; i++) {
                    double b = RND.nextDouble() * TAU, c = Math.sqrt(RND.nextDouble()) * r;
                    out.emit(e, MOTE, x + Math.cos(b) * c, y + 3 + RND.nextDouble() * 2, z + Math.sin(b) * c, 0, -0.3, 0);
                }
                if (age % 3 == 0) put(out, e, SHOCKWAVE, px, y + 0.04, pz, 0.8, 10);
                if (age % 5 == 0) out.emit(Element.NATURE, TWINKLE, px, y + 0.2, pz, 0, 0.06, 0);
            }
            case "thunder_storm" -> {
                // 黒雲が渦を巻き、でたらめな場所へ雷が落ちる
                for (int i = 0; i < 2; i++) {
                    double b = now * 0.07 + i * Math.PI, c = r * RND.nextDouble();
                    out.emit(Element.DARK, CLOUD, x + Math.cos(b) * c, y + 8 + rnd(0.5), z + Math.sin(b) * c, -Math.sin(b) * 0.08, 0, Math.cos(b) * 0.08);
                }
                for (int i = 0; i < 3; i++) out.emit(Element.WATER, MOTE, x + rnd(r), y + 6, z + rnd(r), 0, -0.45, 0);
                if (age % 6 == 0) {
                    bolt(out, e, px + rnd(1), y + 8, pz + rnd(1), px, y, pz, 0.5);
                    put(out, e, BURST, px, y + 0.4, pz, 1.4, 6);
                    put(out, e, SHOCKWAVE, px, y + 0.04, pz, 1.8, 8);
                }
            }
            case "thorn_field" -> {
                // 茨が次々に突き出し、蔓が地面を這う
                if (age % 3 == 0) put(out, e, PILLAR, px, y + 0.45, pz, 0.55, 18);
                if (age < 10) {
                    for (int i = 0; i < 12; i++) {
                        double b = RND.nextDouble() * TAU, c = r * (age + RND.nextDouble()) / 10;
                        put(out, e, PILLAR, x + Math.cos(b) * c, y + 0.4, z + Math.sin(b) * c, 0.5, 24);
                    }
                }
                if (now % 2 == 0) {
                    out.emit(e, MOTE, px, y + 0.1, pz, 0, 0.01, 0);
                    out.emit(e, MOTE, x + Math.cos(now * 0.11) * r, y + 0.2, z + Math.sin(now * 0.11) * r, 0, 0.01, 0);
                }
            }
            case "stasis_field" -> {
                // 粒が宙で淀み、ほとんど動かない
                if (now % 2 == 0) out.emit(e, MOTE, px, y + RND.nextDouble() * 2.5, pz, 0, 0.002, 0);
                if (now % 3 == 0) {
                    double b = now * 0.015;
                    out.emit(e, TWINKLE, x + Math.cos(b) * r, y + 0.3, z + Math.sin(b) * r, 0, 0, 0);
                    out.emit(e, TWINKLE, x - Math.cos(b) * r, y + 0.3, z - Math.sin(b) * r, 0, 0, 0);
                }
                if (age % 30 == 0) put(out, e, SHOCKWAVE, x, y + 0.04, z, r * 2.0, 28);
            }
            case "tornado" -> {
                // 上ほど太くなる漏斗が回り、地面の物を巻き上げる
                for (int i = 0; i < 14; i++) {
                    double t = (i + RND.nextDouble()) / 14.0, rr = 0.4 + t * t * r * 0.75;
                    double b = now * 0.55 + i * 2.4;
                    double c = Math.cos(b), s = Math.sin(b);
                    out.emit(e, i % 3 == 0 ? CLOUD : WISP, x + c * rr, y + t * 6.5, z + s * rr, -s * rr * 0.28, 0.06, c * rr * 0.28);
                }
                for (int i = 0; i < 3; i++) {
                    double b = RND.nextDouble() * TAU, c = Math.cos(b), s = Math.sin(b);
                    out.emit(e, MOTE, x + c * r, y + 0.2, z + s * r, -c * 0.3 - s * 0.25, 0.1, -s * 0.3 + c * 0.25);
                }
            }
            case "blast_mine" -> {
                // 仕掛けはゆっくり点滅する小さな印だけ
                if (age % 20 == 0) {
                    put(out, e, SIGIL, x, y + 0.04, z, 0.9, 12);
                    put(out, e, CORE, x, y + 0.15, z, 0.25, 6);
                }
                if (age == 20) put(out, e, SHOCKWAVE, x, y + 0.05, z, 2.0, 10);
                if (age % 10 == 5) out.emit(e, SPARK, x, y + 0.2, z, rnd(0.04), 0.08, rnd(0.04));
            }
            case "cluster_blast" -> {}
            default -> SpellFx.artZone(out, e, now, x, y, z, r);
        }
    }

    // ---------------------------------------------------------------- 相手や自分に残る効果

    /** 効果が続く間だけ体に付ける演出の長さ（tick）。無ければ 0 */
    public static int markTicks(Spell spell, ArtSpell art) {
        return switch (spell.name()) {
            case "root_bind", "poison_spore", "time_decay", "overcharge", "bark_skin", "weightless" ->
                    art.statuses().get(0).ticks();
            case "flame_wave", "meteor" -> art.burn() * 20;
            case "gravity_flip" -> 30;
            case "repulsion" -> 12;
            default -> 0;
        };
    }

    /** 体に付いた演出（毎 tick）。(x, y, z) は足元、w・h は体の幅と高さ */
    public static void mark(FxOut out, Spell spell, long age, double x, double y, double z, double w, double h) {
        Element e = spell.element();
        double r = w * 0.5 + 0.2;
        double a = age * 0.3;
        switch (spell.name()) {
            case "root_bind" -> {
                if (age % 4 != 0) return;
                for (int i = 0; i < 10; i++) {
                    double b = TAU * i / 10;
                    out.emit(e, MOTE, x + Math.cos(b) * r, y + 0.15 + (i % 5) * h * 0.11, z + Math.sin(b) * r, 0, 0, 0);
                }
                if (age % 12 == 0) put(out, e, PILLAR, x + Math.cos(a) * r, y + h * 0.25, z + Math.sin(a) * r, h * 0.3, 12);
            }
            case "poison_spore" -> {
                if (age % 4 == 0) out.emit(e, SPARK, x + rnd(r), y + RND.nextDouble() * h, z + rnd(r), 0, 0.03, 0);
                if (age % 15 == 0) out.emit(e, CLOUD, x, y + h * 0.8, z, 0, 0.02, 0);
            }
            case "time_decay" -> {
                if (age % 3 == 0) out.emit(e, MOTE, x + rnd(r), y + h * (0.4 + RND.nextDouble() * 0.6), z + rnd(r), 0, -0.05, 0);
            }
            case "flame_wave", "meteor" -> {
                if (age % 3 == 0) out.emit(Element.FIRE, FLAME, x + rnd(r), y + RND.nextDouble() * h * 0.7, z + rnd(r), 0, 0.03, 0);
            }
            case "overcharge" -> {
                if (age % 5 == 0) {
                    double b = RND.nextDouble() * TAU;
                    bolt(out, e, x + Math.cos(b) * r, y + RND.nextDouble() * h, z + Math.sin(b) * r,
                            x + Math.cos(b + 1.5) * r, y + RND.nextDouble() * h, z + Math.sin(b + 1.5) * r, 0.1);
                }
            }
            case "bark_skin" -> {
                if (age % 6 == 0) {
                    out.emit(e, MOTE, x + Math.cos(a) * r, y + h * 0.5 + Math.sin(a * 0.7) * h * 0.4, z + Math.sin(a) * r, 0, 0, 0);
                    out.emit(e, SPARK, x - Math.cos(a) * r, y + h * 0.5, z - Math.sin(a) * r, 0, -0.01, 0);
                }
            }
            case "weightless" -> {
                if (age % 3 == 0) out.emit(e, MOTE, x + rnd(r), y, z + rnd(r), 0, 0.07, 0);
            }
            case "gravity_flip" -> out.emit(e, STREAK, x + rnd(r), y, z + rnd(r), 0, 0.25, 0);
            case "repulsion" -> out.emit(e, WISP, x + rnd(r), y + RND.nextDouble() * h, z + rnd(r), 0, 0, 0);
            default -> {}
        }
    }

    // ---------------------------------------------------------------- 召喚

    /** 召喚した瞬間: 影の門が開き、下から影が噴き上がって形になる */
    public static void summon(FxOut out, double x, double y, double z, double w, double h) {
        Flair.summon(out, x, y, z, w, h);
        Element e = Element.DARK;
        double r = Math.max(0.8, w);
        put(out, e, SIGIL, x, y + 0.04, z, r * 1.6, 36);
        put(out, e, SHOCKWAVE, x, y + 0.06, z, r * 3.0, 16);
        for (int i = 0; i < 4; i++) {
            double a = TAU * i / 4;
            put(out, e, PILLAR, x + Math.cos(a) * r, y + h * 0.4, z + Math.sin(a) * r, h * 0.45, 16 + i * 2);
        }
        for (int i = 0; i < 30; i++) {
            out.emit(e, i % 3 == 0 ? CLOUD : FLAME, x + rnd(w * 0.5), y + rnd(0.1), z + rnd(w * 0.5), 0, 0.03 + RND.nextDouble() * h * 0.06, 0);
        }
        ring(out, e, MOTE, x, y + h, z, r * 1.5, 16, -0.12, -0.04);
    }

    /** 召喚獣が消える瞬間: 形が崩れて影に沈む */
    public static void vanish(FxOut out, double x, double y, double z, double w, double h) {
        Element e = Element.DARK;
        put(out, e, SIGIL, x, y + 0.04, z, Math.max(0.8, w) * 1.4, 20);
        for (int i = 0; i < 30; i++) {
            out.emit(e, i % 3 == 0 ? CLOUD : MOTE, x + rnd(w * 0.5), y + RND.nextDouble() * h, z + rnd(w * 0.5), rnd(0.02), -0.08, rnd(0.02));
        }
    }
}
