package com.arcanelegacy.fx;

import com.arcanelegacy.spell.Element;

import java.util.Iterator;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.IntConsumer;

import static com.arcanelegacy.fx.FxSprite.*;

/**
 * スペル名と効果に合わせた、派手な多段の追加演出（MC 非依存）。{@link SpellFx}・{@link ArtFx} の演出に重ねる。
 * 時間差の段は {@link #tick} で進める（各ローダーの magic/FlairTicker がサーバー tick ごとに呼ぶ）。
 */
public final class Flair {
    private static final Random RND = new Random();
    private static final double TAU = Math.PI * 2;
    private static final ConcurrentLinkedQueue<Task> TASKS = new ConcurrentLinkedQueue<>();

    private static final class Task {
        private final IntConsumer step;
        private final int from, until;
        private int age;

        private Task(int from, int until, IntConsumer step) {
            this.from = from;
            this.until = until;
            this.step = step;
        }
    }

    private Flair() {}

    public static void tick() {
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            t.age++;
            if (t.age >= t.from) t.step.accept(t.age - t.from);
            if (t.age >= t.until) it.remove();
        }
    }

    /** ワールドを閉じるときに残りを捨てる */
    public static void clear() {
        TASKS.clear();
    }

    /** delay tick 後から times 回、毎 tick 呼ぶ（引数は 0 からの回数） */
    private static void run(int delay, int times, IntConsumer step) {
        TASKS.add(new Task(delay, delay + times - 1, step));
    }

    private static void later(int delay, Runnable r) {
        run(delay, 1, i -> r.run());
    }

    // ---------------------------------------------------------------- 部品

    private static double rnd(double spread) {
        return (RND.nextDouble() * 2 - 1) * spread;
    }

    private static void put(FxOut out, Element e, FxSprite s, double x, double y, double z, double size, int life) {
        out.emit(e, s, x, y, z, size, life, 0);
    }

    private static void spray(FxOut out, Element e, FxSprite s, double x, double y, double z, int n, double speed) {
        for (int i = 0; i < n; i++) {
            double vx = RND.nextGaussian(), vy = RND.nextGaussian(), vz = RND.nextGaussian();
            double sp = speed * (0.5 + RND.nextDouble() * 0.5) / Math.max(1e-3, Math.sqrt(vx * vx + vy * vy + vz * vz));
            out.emit(e, s, x, y, z, vx * sp, vy * sp, vz * sp);
        }
    }

    /** 半径 r の輪。out は外向き、spin は回る向きの速さ、up は上向き */
    private static void ring(FxOut out, Element e, FxSprite s, double x, double y, double z, double r, int n,
                             double outward, double spin, double up) {
        for (int i = 0; i < n; i++) {
            double a = TAU * i / n, c = Math.cos(a), si = Math.sin(a);
            out.emit(e, s, x + c * r, y, z + si * r, c * outward - si * spin, up, si * outward + c * spin);
        }
    }

    private static void column(FxOut out, Element e, double x, double y, double z, double h, double size, int life) {
        for (double d = size; d < h; d += size * 1.6) put(out, e, PILLAR, x, y + d, z, size, life);
    }

    /** 時間差で外へ広がる三段の衝撃波と閃光 */
    private static void nova(FxOut out, Element e, double x, double y, double z, double r) {
        put(out, e, CORE, x, y + 1, z, r * 0.8, 8);
        for (int k = 0; k < 3; k++) {
            int n = k;
            later(1 + k * 4, () -> {
                put(out, e, SHOCKWAVE, x, y + 0.05 + n * 0.05, z, r * (1.4 + n * 0.8), 14);
                put(out, e, BURST, x, y + 1 + n * 0.6, z, r * (1.1 - n * 0.2), 10);
                ring(out, e, SPARK, x, y + 0.2, z, r * 0.3 * (n + 1), 24, 0.25, 0, 0.05);
            });
        }
    }

    /** 足元から空まで回りながら昇る二重螺旋 */
    private static void vortex(FxOut out, Element e, FxSprite s, double x, double y, double z, double r, double h, int ticks) {
        run(0, ticks, i -> {
            for (int k = 0; k < 6; k++) {
                double t = (i + k / 6.0) / ticks, a = t * TAU * 3;
                for (int arm = 0; arm < 2; arm++) {
                    double b = a + arm * Math.PI, rr = r * (1 - t * 0.6);
                    out.emit(e, s, x + Math.cos(b) * rr, y + t * h, z + Math.sin(b) * rr, 0, 0.03, 0);
                }
            }
        });
    }

    /** 円周上に順番に立つ柱 */
    private static void pillarRing(FxOut out, Element e, double x, double y, double z, double r, int n, double h) {
        run(0, n, i -> {
            double a = TAU * i / n, px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r;
            column(out, e, px, y, pz, h, 0.5, 16);
            put(out, e, BURST, px, y + 0.4, pz, 1.0, 8);
            spray(out, e, SPARK, px, y + 0.6, pz, 6, 0.2);
        });
    }

    /** 空から地点のまわりへ降り注ぐ */
    private static void rain(FxOut out, Element e, FxSprite s, double x, double y, double z, double r, double h,
                             int perTick, int delay, int ticks) {
        run(delay, ticks, i -> {
            for (int k = 0; k < perTick; k++) {
                double a = RND.nextDouble() * TAU, d = Math.sqrt(RND.nextDouble()) * r;
                out.emit(e, s, x + Math.cos(a) * d, y + h + rnd(0.5), z + Math.sin(a) * d, 0, -0.4, 0);
            }
        });
    }

    // ---------------------------------------------------------------- スペルごと

    /** (x, y, z) は足元・着弾点 */
    public static void play(FxOut out, String name, double x, double y, double z) {
        switch (name) {
            // ---- 火
            case "fireball" -> {
                Element e = Element.FIRE;
                nova(out, e, x, y - 0.8, z, 2.2);
                later(3, () -> {
                    column(out, e, x, y - 1, z, 4, 0.6, 12);
                    spray(out, e, FLAME, x, y, z, 24, 0.25);
                });
                rain(out, e, MOTE, x, y, z, 2.5, 2.5, 3, 4, 14);
            }
            case "prominence" -> {
                Element e = Element.FIRE;
                nova(out, e, x, y, z, 2.0);
                vortex(out, e, FLAME, x, y, z, 1.8, 5, 18);
                // 紅炎の弧が体から噴き出して戻る
                run(6, 5, i -> {
                    double a = i * TAU / 5;
                    for (int k = 0; k <= 16; k++) {
                        double t = k / 16.0, d = Math.sin(t * Math.PI) * 2.4;
                        out.emit(e, FLAME, x + Math.cos(a + t) * d, y + 0.4 + t * 1.8, z + Math.sin(a + t) * d, 0, 0.02, 0);
                    }
                });
            }
            case "burning" -> {
                Element e = Element.FIRE;
                pillarRing(out, e, x, y, z, 2.2, 8, 3);
                later(8, () -> {
                    column(out, e, x, y, z, 10, 1.2, 18);
                    nova(out, e, x, y, z, 2.4);
                });
                vortex(out, e, FLAME, x, y, z, 1.6, 8, 20);
            }
            case "flame_wave" -> {
                nova(out, Element.FIRE, x, y - 1, z, 1.6);
            }
            // ---- 水
            case "aqua_bolt" -> {
                Element e = Element.WATER;
                nova(out, e, x, y - 0.8, z, 1.8);
                spray(out, e, MOTE, x, y, z, 40, 0.5);
                later(4, () -> ring(out, e, FLAME, x, y - 0.6, z, 0.8, 18, 0.18, 0, 0.12));
                rain(out, e, MOTE, x, y, z, 2.0, 2.5, 4, 5, 12);
            }
            case "aqua_veil" -> {
                Element e = Element.WATER;
                vortex(out, e, WISP, x, y, z, 1.8, 3.5, 20);
                for (int k = 0; k < 3; k++) {
                    int n = k;
                    later(4 + k * 5, () -> ring(out, e, MOTE, x, y + 0.2 + n * 0.8, z, 1.4, 30, 0, 0.18, 0));
                }
                later(18, () -> nova(out, e, x, y, z, 1.8));
            }
            case "geyser" -> {
                Element e = Element.WATER;
                run(0, 12, i -> {
                    column(out, e, x + rnd(0.4), y, z + rnd(0.4), 7, 0.7, 6);
                    for (int k = 0; k < 8; k++) out.emit(e, STREAK, x + rnd(0.6), y + 0.2, z + rnd(0.6), 0, 0.8, 0);
                });
                later(8, () -> ring(out, e, FLAME, x, y + 7, z, 0.6, 24, 0.22, 0, 0.1));
                rain(out, e, MOTE, x, y, z, 4, 6, 8, 10, 20);
                nova(out, e, x, y, z, 2.4);
            }
            case "healing_rain" -> {
                Element e = Element.WATER;
                vortex(out, Element.LIGHT, TWINKLE, x, y, z, 3, 5, 24);
                later(6, () -> put(out, e, SHOCKWAVE, x, y + 0.05, z, 10, 24));
            }
            case "purify" -> {
                column(out, Element.LIGHT, x, y, z, 8, 0.8, 18);
                later(5, () -> nova(out, Element.WATER, x, y, z, 2.0));
                vortex(out, Element.LIGHT, TWINKLE, x, y, z, 1.4, 4, 16);
            }
            // ---- 雷
            case "thunderbolt" -> {
                Element e = Element.LIGHTNING;
                nova(out, e, x, y, z, 2.2);
                // 続けて小さな雷が周りに落ちる
                run(3, 6, i -> {
                    double a = i * 2.4, px = x + Math.cos(a) * 2.2, pz = z + Math.sin(a) * 2.2;
                    column(out, e, px, y, pz, 8, 0.4, 5);
                    put(out, e, BURST, px, y + 0.3, pz, 1.0, 6);
                    spray(out, e, SPARK, px, y + 0.3, pz, 8, 0.3);
                });
            }
            case "overcharge" -> {
                Element e = Element.LIGHTNING;
                pillarRing(out, e, x, y, z, 2.0, 6, 5);
                later(8, () -> nova(out, e, x, y, z, 2.2));
            }
            // ---- 自然
            case "regrowth" -> {
                Element e = Element.NATURE;
                vortex(out, e, MOTE, x, y, z, 2.0, 4, 24);
                run(2, 8, i -> ring(out, e, SPARK, x, y + 0.1, z, 0.4 + i * 0.4, 8 + i * 3, 0, 0, 0.05));
                later(14, () -> {
                    spray(out, e, MOTE, x, y + 3, z, 40, 0.3);
                    nova(out, e, x, y, z, 1.6);
                });
            }
            case "bark_skin" -> {
                pillarRing(out, Element.NATURE, x, y, z, 1.4, 10, 2.4);
                later(12, () -> nova(out, Element.NATURE, x, y, z, 1.6));
            }
            case "root_bind" -> {
                Element e = Element.NATURE;
                pillarRing(out, e, x, y, z, 2.4, 10, 2);
                later(10, () -> {
                    column(out, e, x, y, z, 4, 0.6, 24);
                    spray(out, e, SPARK, x, y + 1, z, 30, 0.25);
                });
            }
            case "poison_spore" -> {
                Element e = Element.NATURE;
                for (int k = 0; k < 4; k++) {
                    double a = k * TAU / 4;
                    later(4 + k * 2, () -> {
                        double px = x + Math.cos(a) * 2.5, pz = z + Math.sin(a) * 2.5;
                        put(out, e, BURST, px, y + 0.8, pz, 1.4, 8);
                        spray(out, e, CLOUD, px, y + 0.8, pz, 8, 0.1);
                        spray(out, e, SPARK, px, y + 0.8, pz, 14, 0.25);
                    });
                }
            }
            // ---- 光
            case "radiance" -> {
                Element e = Element.LIGHT;
                nova(out, e, x, y, z, 4);
                column(out, e, x, y, z, 14, 1.2, 22);
                run(2, 12, i -> {
                    for (int k = 0; k < 8; k++) {
                        double a = k * TAU / 8 + i * 0.08, d = 1 + i * 0.6;
                        put(out, e, TWINKLE, x + Math.cos(a) * d, y + 1.2, z + Math.sin(a) * d, 0.5, 8);
                    }
                });
            }
            case "judgment" -> {
                Element e = Element.LIGHT;
                put(out, e, SIGIL, x, y + 13, z, 6, 30);
                pillarRing(out, e, x, y, z, 5, 12, 8);
                later(6, () -> {
                    column(out, e, x, y, z, 16, 2.4, 20);
                    nova(out, e, x, y, z, 5);
                });
                rain(out, e, FLAME, x, y, z, 5, 7, 3, 10, 20);
            }
            case "sanctuary" -> {
                Element e = Element.LIGHT;
                pillarRing(out, e, x, y, z, 4, 12, 4);
                later(12, () -> {
                    nova(out, e, x, y, z, 3);
                    column(out, e, x, y, z, 9, 0.9, 20);
                });
            }
            case "light_shield" -> {
                Element e = Element.LIGHT;
                // 光の球殻が下から組み上がる
                run(0, 12, i -> {
                    double t = (i + 0.5) / 12.0, r = Math.sin(t * Math.PI) * 1.4;
                    ring(out, e, TWINKLE, x, y + 1 - Math.cos(t * Math.PI) * 1.4, z, r, (int) (8 + r * 16), 0, 0, 0);
                });
                later(12, () -> nova(out, e, x, y, z, 1.8));
            }
            // ---- 闇
            case "shadow_bind" -> {
                Element e = Element.DARK;
                run(0, 10, i -> ring(out, e, MOTE, x, y + 0.2 + i * 0.1, z, 3.5 - i * 0.3, 24, -0.05, 0.12, 0));
                later(10, () -> {
                    nova(out, e, x, y, z, 2.0);
                    column(out, e, x, y, z, 6, 0.8, 24);
                });
                pillarRing(out, e, x, y, z, 2.0, 6, 3);
            }
            // ---- 爆発
            case "blast" -> {
                Element e = Element.EXPLOSION;
                nova(out, e, x, y, z, 3.5);
                for (int k = 0; k < 6; k++) {
                    later(3 + k * 2, () -> SpellFx.fieldBlast(out, e, x + rnd(3), y + rnd(0.5), z + rnd(3), 2.2));
                }
                later(6, () -> {
                    for (int i = 0; i < 8; i++) put(out, e, PUFF, x + rnd(1), y + 1 + i * 0.6, z + rnd(1), 1.6, 30);
                });
            }
            case "spark_bomb" -> {
                Element e = Element.EXPLOSION;
                run(2, 5, i -> {
                    double px = x + rnd(1.8), py = y + 0.5 + rnd(0.8), pz = z + rnd(1.8);
                    put(out, e, BURST, px, py, pz, 1.2, 6);
                    spray(out, e, TWINKLE, px, py, pz, 12, 0.35);
                });
            }
            case "blast_mine", "cluster_blast" -> {
                Element e = Element.EXPLOSION;
                nova(out, e, x, y, z, 2.6);
                later(3, () -> {
                    column(out, e, x, y, z, 5, 0.9, 10);
                    spray(out, e, MOTE, x, y + 1, z, 30, 0.6);
                });
            }
            // ---- 風
            case "gale" -> {
                Element e = Element.WIND;
                vortex(out, e, WISP, x, y, z, 4, 7, 20);
                nova(out, e, x, y, z, 3);
                run(0, 10, i -> ring(out, e, MOTE, x, y + 0.3 + i * 0.35, z, 1.0 + i * 0.25, 20, 0.12, 0.45, 0.05));
            }
            case "tailwind" -> {
                Element e = Element.WIND;
                vortex(out, e, WISP, x, y, z, 1.8, 4.5, 18);
                later(10, () -> ring(out, e, STREAK, x, y + 0.2, z, 0.8, 30, 0.35, 0, 0.2));
            }
            case "air_dash", "wind_blade" -> nova(out, Element.WIND, x, y - 1, z, 1.4);
            case "tornado" -> vortex(out, Element.WIND, STREAK, x, y, z, 5, 9, 30);
            // ---- 時間
            case "time_rewind" -> {
                Element e = Element.TIME;
                // 輪が外から内へ巻き戻る
                run(0, 10, i -> ring(out, e, WISP, x, y + 2.2 - i * 0.2, z, 3 - i * 0.25, 24, -0.1, -0.15, 0));
                later(10, () -> nova(out, e, x, y, z, 2));
            }
            case "clock_up" -> {
                Element e = Element.TIME;
                for (int k = 0; k < 4; k++) {
                    later(k * (6 - k), () -> {
                        put(out, e, SHOCKWAVE, x, y + 0.05, z, 4, 8);
                        ring(out, e, STREAK, x, y + 0.2, z, 1.0, 20, 0, 0, 0.45);
                    });
                }
            }
            case "time_decay" -> {
                Element e = Element.TIME;
                run(0, 12, i -> ring(out, e, TWINKLE, x, y + 1.2, z, 2.4 - i * 0.18, 12, 0, 0.3, 0));
                later(12, () -> nova(out, e, x, y, z, 2));
            }
            case "stasis_field" -> {
                Element e = Element.TIME;
                run(0, 8, i -> ring(out, e, TWINKLE, x, y + i * 0.5, z, 5 * Math.cos(i * 0.17), 36, 0, 0, 0));
            }
            // ---- 重力
            case "gravity_flip" -> {
                Element e = Element.GRAVITY;
                vortex(out, e, STREAK, x, y, z, 4, 8, 16);
                later(5, () -> put(out, e, SHOCKWAVE, x, y + 6, z, 9, 18));
                later(16, () -> nova(out, e, x, y + 5, z, 3));
            }
            case "repulsion" -> nova(out, Element.GRAVITY, x, y - 1, z, 2.6);
            case "weightless" -> vortex(out, Element.GRAVITY, TWINKLE, x, y, z, 2, 6, 28);
            default -> {}
        }
    }

    /** 直線の魔法（a から b へ）: 光線を何重にも巻き、通り道で順に弾けさせる */
    public static void beam(FxOut out, Element e, double ax, double ay, double az, double bx, double by, double bz) {
        double dx = bx - ax, dy = by - ay, dz = bz - az;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        int n = Math.max(1, (int) (len / 3));
        run(1, n, i -> {
            double t = (i + 1) / (double) n;
            put(out, e, BURST, ax + dx * t, ay + dy * t, az + dz * t, 1.2, 7);
            spray(out, e, SPARK, ax + dx * t, ay + dy * t, az + dz * t, 8, 0.2);
        });
        later(n, () -> nova(out, e, bx, by - 1, bz, 1.8));
    }

    /** 召喚: 影の渦と柱 */
    public static void summon(FxOut out, double x, double y, double z, double w, double h) {
        vortex(out, Element.DARK, FLAME, x, y, z, Math.max(1.2, w * 1.4), h + 2, 16);
        later(14, () -> nova(out, Element.DARK, x, y, z, Math.max(1.4, w)));
    }
}
