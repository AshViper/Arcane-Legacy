package com.arcanelegacy.fx;

/**
 * 自然の魔法の立体モデル（MC 非依存）。各ローダーの NatureRenderer が不透明の四角形として描く。
 * 座標は足元が原点。陰影は面の向きから色へ焼き込む。
 */
public final class NatureMesh {
    public enum Kind {
        /** 根の束縛: 地面から根が伸びて相手に巻き付く */
        ROOTS,
        /** 茨の園: 這う茨の茎と薔薇 */
        ROSES,
        /** 毒の胞子: 大きなベニテングダケと舞う胞子 */
        MUSHROOM
    }

    private static final double TAU = Math.PI * 2;

    /** 頂点の出し先。4 回で四角形 1 枚。(u, v) は textures/entity/nature.png 上の位置、(r, g, b) は掛ける色 */
    public interface Out {
        void vertex(float x, float y, float z, float u, float v, float r, float g, float b);
    }

    /** 素材。tile はテクスチャの 4x2 のマス番号、(r, g, b) は掛ける色 */
    private record Mat(int tile, float r, float g, float b) {}

    private static final Mat BARK = new Mat(0, 1F, 1F, 1F);
    private static final Mat BARK_DARK = new Mat(0, 0.7F, 0.68F, 0.66F);
    private static final Mat THORN = new Mat(0, 1F, 0.7F, 0.6F);
    private static final Mat STEM = new Mat(1, 1F, 1F, 1F);
    private static final Mat ROSE = new Mat(2, 1F, 1F, 1F);
    private static final Mat ROSE_DARK = new Mat(2, 0.68F, 0.6F, 0.65F);
    private static final Mat LEAF = new Mat(3, 1F, 1F, 1F);
    private static final Mat CAP = new Mat(4, 1F, 1F, 1F);
    private static final Mat STALK = new Mat(5, 1F, 1F, 1F);
    private static final Mat GILLS = new Mat(6, 1F, 1F, 1F);
    private static final Mat WART = new Mat(7, 1F, 1F, 1F);
    private static final Mat SPORE = new Mat(7, 0.75F, 0.95F, 0.35F);

    /** 四角形にマス全体を貼るときの角 (u, v) */
    private static final double[][] FULL = {{0, 1}, {1, 1}, {1, 0}, {0, 0}};

    private NatureMesh() {}

    /**
     * @param radius 茨の園・胞子が広がる半径
     * @param width  根が縛る相手の幅
     * @param height 根が縛る相手の高さ
     */
    public static void draw(Out out, Kind kind, double age, int duration, double radius,
                            double width, double height) {
        if (age >= duration) return;
        switch (kind) {
            case ROOTS -> roots(out, age, duration, width, height);
            case ROSES -> roses(out, age, duration, radius);
            case MUSHROOM -> mushroom(out, age, duration, radius);
        }
    }

    /** 0..1 の伸び具合。出るときは grow tick で伸び、消える前の 10 tick で縮む */
    private static double grown(double age, int duration, double delay, double grow) {
        double in = clamp((age - delay) / grow), outro = clamp((duration - age) / 10);
        return Math.min(1 - (1 - in) * (1 - in), outro);
    }

    // ---------------------------------------------------------------- 根

    private static void roots(Out out, double age, int duration, double width, double height) {
        double body = width * 0.5 + 0.06;
        // 太い根: 外の地面から出て、体へ寄りながら螺旋に締め上げる
        int main = 6;
        for (int k = 0; k < main; k++) {
            double g = grown(age, duration, k * 0.6, 9);
            if (g <= 0) continue;
            double a0 = TAU * k / main, dir = k % 2 == 0 ? 1 : -1;
            double top = height * (0.68 + 0.24 * rand(k, 1));
            int n = 28;
            double[][] p = new double[n + 1][];
            double[] w = new double[n + 1];
            for (int i = 0; i <= n; i++) {
                double t = g * i / n;
                double close = clamp(t / 0.3);
                double d = body + (1 - close) * (0.7 + width * 0.5);
                double a = a0 + dir * Math.max(0, t - 0.15) * TAU * 0.95;
                double y = t < 0.3 ? -0.15 + Math.sin(close * Math.PI * 0.5) * height * 0.2
                        : height * 0.2 - 0.15 + (t - 0.3) / 0.7 * (top - height * 0.2);
                p[i] = new double[] {Math.cos(a) * d, y, Math.sin(a) * d};
                w[i] = (0.11 + width * 0.03) * (1 - 0.8 * i / n);
            }
            tube(out, p, w, k % 2 == 0 ? BARK : BARK_DARK);
            // 枝分かれした細い根
            for (int b = 8; b < n; b += 7) {
                double[] s = p[b];
                double a = Math.atan2(s[2], s[0]) + (rand(k, b) - 0.5);
                double[] tip = {s[0] + Math.cos(a) * 0.28, s[1] + 0.18, s[2] + Math.sin(a) * 0.28};
                tube(out, new double[][] {s, tip}, new double[] {w[b] * 0.55, 0.008}, BARK);
            }
        }
        // 胴を縛る輪
        for (int k = 0; k < 3; k++) {
            double g = grown(age, duration, 8 + k * 2, 6);
            if (g <= 0) continue;
            int n = 24;
            double[][] p = new double[n + 1][];
            double[] w = new double[n + 1];
            double y = height * (0.22 + k * 0.2), tilt = (k % 2 == 0 ? 1 : -1) * height * 0.07;
            for (int i = 0; i <= n; i++) {
                double a = TAU * g * i / n + k * 2.1;
                p[i] = new double[] {Math.cos(a) * (body + 0.03), y + Math.sin(a) * tilt, Math.sin(a) * (body + 0.03)};
                w[i] = 0.065;
            }
            tube(out, p, w, BARK_DARK);
        }
        // 地面に張った根
        for (int k = 0; k < 9; k++) {
            double g = grown(age, duration, 0, 7);
            if (g <= 0) continue;
            double a = TAU * (k + 0.5) / 9, len = (0.9 + rand(k, 5)) * g;
            double[][] p = new double[7][];
            double[] w = new double[7];
            for (int i = 0; i <= 6; i++) {
                double t = i / 6.0, d = body + 0.4 + len * t, b = a + Math.sin(t * 5 + k) * 0.18;
                p[i] = new double[] {Math.cos(b) * d, 0.06 * (1 - t), Math.sin(b) * d};
                w[i] = 0.08 * (1 - t) + 0.01;
            }
            tube(out, p, w, BARK_DARK);
        }
    }

    // ---------------------------------------------------------------- 薔薇

    private static void roses(Out out, double age, int duration, double r) {
        // 中心から渦を巻いて這う茨と、縁を囲む茨
        for (int k = 0; k < 14; k++) {
            double g = grown(age, duration, k % 7, 14);
            if (g <= 0) continue;
            boolean rim = k >= 8;
            int n = 22;
            double[][] p = new double[n + 1][];
            double[] w = new double[n + 1];
            for (int i = 0; i <= n; i++) {
                double t = g * i / n;
                double a = rim ? TAU * (k - 8) / 6 + t * TAU / 4.5 : TAU * k / 8 + t * 1.7;
                double d = rim ? r * (0.96 + Math.sin(t * 9 + k) * 0.04) : r * 0.92 * t;
                double y = 0.07 + Math.abs(Math.sin(t * (rim ? 8 : 10) + k)) * (rim ? 0.45 : 0.25);
                p[i] = new double[] {Math.cos(a) * d, y, Math.sin(a) * d};
                w[i] = 0.075 * (1 - 0.5 * i / n);
            }
            tube(out, p, w, STEM);
            for (int i = 2; i < n; i += 2) thorn(out, p[i], w[i], k * 31 + i);
        }
        // 立ち上がる茎と花
        int flowers = 28;
        for (int k = 0; k < flowers; k++) {
            double g = grown(age, duration, 4 + rand(k, 7) * 10, 12);
            if (g <= 0) continue;
            double a = k * 2.39996, d = r * 0.9 * Math.sqrt((k + 0.5) / flowers);
            double x = Math.cos(a) * d, z = Math.sin(a) * d;
            double h = (0.55 + rand(k, 8) * 0.9) * g;
            double lx = (rand(k, 9) - 0.5) * 0.4, lz = (rand(k, 10) - 0.5) * 0.4;
            double[][] p = new double[7][];
            double[] w = new double[7];
            for (int i = 0; i <= 6; i++) {
                double t = i / 6.0;
                p[i] = new double[] {x + lx * t * t, h * t, z + lz * t * t};
                w[i] = 0.045 - 0.015 * t;
            }
            tube(out, p, w, STEM);
            thorn(out, p[2], w[2], k * 13 + 1);
            thorn(out, p[4], w[4], k * 13 + 2);
            for (int i = 0; i < 2; i++) {
                double b = rand(k, 11 + i) * TAU;
                leaf(out, p[2 + i * 2], b, 0.36 * g);
            }
            flower(out, p[6], (0.3 + rand(k, 14) * 0.14) * g, k);
        }
    }

    /** 外側ほど開いた花びらを 3 段重ね、中心につぼみ */
    private static void flower(Out out, double[] c, double size, int seed) {
        for (int layer = 0; layer < 3; layer++) {
            int petals = 6 - layer;
            double reach = size * (1.0 - layer * 0.27), lift = size * (0.25 + layer * 0.28);
            Mat col = layer == 1 ? ROSE_DARK : ROSE;
            for (int i = 0; i < petals; i++) {
                double a = TAU * i / petals + layer * 0.6 + seed, half = Math.PI / petals * 1.15;
                double[] base0 = {c[0] + Math.cos(a - half) * reach * 0.25, c[1], c[2] + Math.sin(a - half) * reach * 0.25};
                double[] base1 = {c[0] + Math.cos(a + half) * reach * 0.25, c[1], c[2] + Math.sin(a + half) * reach * 0.25};
                double[] tip0 = {c[0] + Math.cos(a - half * 0.7) * reach, c[1] + lift, c[2] + Math.sin(a - half * 0.7) * reach};
                double[] tip1 = {c[0] + Math.cos(a + half * 0.7) * reach, c[1] + lift, c[2] + Math.sin(a + half * 0.7) * reach};
                quad(out, base0, base1, tip1, tip0, col);
            }
        }
        double[] bud = {c[0], c[1] + size * 0.45, c[2]};
        blob(out, bud, size * 0.28, ROSE_DARK);
    }

    private static void leaf(Out out, double[] c, double a, double len) {
        double dx = Math.cos(a), dz = Math.sin(a);
        double[] left = {c[0] + dx * len * 0.5 - dz * len * 0.28, c[1] + len * 0.2, c[2] + dz * len * 0.5 + dx * len * 0.28};
        double[] right = {c[0] + dx * len * 0.5 + dz * len * 0.28, c[1] + len * 0.2, c[2] + dz * len * 0.5 - dx * len * 0.28};
        double[] tip = {c[0] + dx * len, c[1] + len * 0.12, c[2] + dz * len};
        quad(out, c, left, tip, right, LEAF, new double[][] {{0.5, 1}, {0, 0.5}, {0.5, 0}, {1, 0.5}});
    }

    private static void thorn(Out out, double[] c, double width, int seed) {
        double a = rand(seed, 20) * TAU, len = width + 0.12;
        double[] tip = {c[0] + Math.cos(a) * len, c[1] + 0.05 + rand(seed, 21) * 0.08, c[2] + Math.sin(a) * len};
        tube(out, new double[][] {c, tip}, new double[] {width * 0.6, 0.004}, THORN);
    }

    // ---------------------------------------------------------------- ベニテングダケ

    private static void mushroom(Out out, double age, int duration, double r) {
        double g = grown(age, duration, 0, 10);
        if (g > 0) {
            // 生えた直後に少し弾む
            double s = g * (1 + 0.12 * Math.sin(clamp((age - 7) / 10) * Math.PI));
            // 柄: 根元がふくらむ
            lathe(out, new double[][] {{0.46, 0}, {0.55, 0.2}, {0.40, 0.55}, {0.31, 1.2}, {0.29, 2.2}}, s, STALK);
            // つば
            lathe(out, new double[][] {{0.54, 1.45}, {0.31, 1.75}}, s, GILLS);
            // ひだ（傘の裏）
            lathe(out, new double[][] {{0.29, 2.2}, {1.55, 1.98}}, s, GILLS);
            for (int i = 0; i < 28; i++) {
                double a = TAU * i / 28, c = Math.cos(a), n = Math.sin(a);
                quad(out, new double[] {c * 0.3 * s, 2.18 * s, n * 0.3 * s}, new double[] {c * 1.52 * s, 1.965 * s, n * 1.52 * s},
                        new double[] {c * 1.45 * s, 1.88 * s, n * 1.45 * s}, new double[] {c * 0.35 * s, 2.05 * s, n * 0.35 * s}, STALK);
            }
            // 傘
            double[][] cap = {{1.55, 1.98}, {1.68, 2.12}, {1.52, 2.45}, {1.18, 2.82}, {0.70, 3.08}, {0.0, 3.18}};
            lathe(out, cap, s, CAP);
            // 傘の白いいぼ
            for (int i = 0; i < 26; i++) {
                double u = 0.5 + 4.2 * Math.sqrt(rand(i, 30));
                int seg = Math.min(cap.length - 2, (int) u);
                double f = u - seg, a = i * 2.39996;
                double rr = cap[seg][0] + (cap[seg + 1][0] - cap[seg][0]) * f;
                double y = cap[seg][1] + (cap[seg + 1][1] - cap[seg][1]) * f;
                blob(out, new double[] {Math.cos(a) * rr * s, (y + 0.02) * s, Math.sin(a) * rr * s},
                        (0.07 + rand(i, 31) * 0.1) * s, WART);
            }
        }
        // 胞子: 傘の下と上から噴き出し、漂いながら範囲いっぱいに広がる
        double fade = clamp((duration - age) / 15);
        for (int i = 0; i < 220; i++) {
            double t = (age - 8 - rand(i, 40) * (duration * 0.5)) / (30 + rand(i, 41) * 20);
            if (t <= 0 || t >= 1) continue;
            double a = rand(i, 42) * TAU + t * 1.2, d = 0.6 + (r - 0.6) * (1 - (1 - t) * (1 - t)) * (0.4 + 0.6 * rand(i, 43));
            double y = 2.1 + Math.sin(t * Math.PI) * (0.3 + rand(i, 44) * 1.4) - t * t * 1.7 + Math.sin(age * 0.2 + i) * 0.08;
            double size = (0.03 + rand(i, 45) * 0.04) * fade * Math.min(1, (1 - t) * 4);
            blob(out, new double[] {Math.cos(a) * d, y, Math.sin(a) * d}, size, i % 3 == 0 ? WART : SPORE);
        }
    }

    // ---------------------------------------------------------------- 部品

    /** (半径, 高さ) の折れ線を Y 軸まわりに回した形 */
    private static void lathe(Out out, double[][] profile, double s, Mat col) {
        int n = 24;
        for (int k = 0; k + 1 < profile.length; k++) {
            double r0 = profile[k][0] * s, y0 = profile[k][1] * s, r1 = profile[k + 1][0] * s, y1 = profile[k + 1][1] * s;
            double v0 = 1 - (double) k / (profile.length - 1), v1 = 1 - (double) (k + 1) / (profile.length - 1);
            for (int i = 0; i < n; i++) {
                double a = TAU * i / n, b = TAU * (i + 1) / n;
                double u0 = (i % 6) / 6.0, u1 = u0 + 1 / 6.0;
                quad(out, new double[] {Math.cos(a) * r0, y0, Math.sin(a) * r0}, new double[] {Math.cos(b) * r0, y0, Math.sin(b) * r0},
                        new double[] {Math.cos(b) * r1, y1, Math.sin(b) * r1}, new double[] {Math.cos(a) * r1, y1, Math.sin(a) * r1}, col,
                        new double[][] {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}});
            }
        }
    }

    /** 点列に沿った太さ付きの管（断面は六角形） */
    private static void tube(Out out, double[][] p, double[] w, Mat col) {
        int sides = 6;
        double[][] prev = null;
        for (int i = 0; i < p.length; i++) {
            double[] from = p[Math.max(0, i - 1)], to = p[Math.min(p.length - 1, i + 1)];
            double[] d = unit(to[0] - from[0], to[1] - from[1], to[2] - from[2]);
            double[] u = Math.abs(d[1]) > 0.99 ? new double[] {1, 0, 0} : unit(d[2], 0, -d[0]);
            double[] v = {d[1] * u[2] - d[2] * u[1], d[2] * u[0] - d[0] * u[2], d[0] * u[1] - d[1] * u[0]};
            double[][] ring = new double[sides][3];
            for (int j = 0; j < sides; j++) {
                double a = TAU * j / sides;
                for (int k = 0; k < 3; k++) ring[j][k] = p[i][k] + (u[k] * Math.cos(a) + v[k] * Math.sin(a)) * w[i];
            }
            if (prev != null) {
                double band = (i % 2) * 0.5;
                for (int j = 0; j < sides; j++) {
                    int m = (j + 1) % sides;
                    double u0 = (double) j / sides, u1 = (double) (j + 1) / sides;
                    quad(out, prev[j], prev[m], ring[m], ring[j], col,
                            new double[][] {{u0, band + 0.5}, {u1, band + 0.5}, {u1, band}, {u0, band}});
                }
            }
            prev = ring;
        }
    }

    /** 小さな八面体 */
    private static void blob(Out out, double[] c, double s, Mat col) {
        if (s <= 0.002) return;
        double[] up = {c[0], c[1] + s, c[2]}, down = {c[0], c[1] - s, c[2]};
        double[][] side = {{c[0] + s, c[1], c[2]}, {c[0], c[1], c[2] + s}, {c[0] - s, c[1], c[2]}, {c[0], c[1], c[2] - s}};
        for (int i = 0; i < 4; i++) {
            double[] a = side[i], b = side[(i + 1) % 4];
            quad(out, up, a, b, up, col);
            quad(out, down, b, a, down, col);
        }
    }

    private static void quad(Out out, double[] a, double[] b, double[] c, double[] d, Mat mat) {
        quad(out, a, b, c, d, mat, FULL);
    }

    /** 四角形 1 枚。上や南を向く面ほど明るい。uv は各頂点のマス内の位置（0..1） */
    private static void quad(Out out, double[] a, double[] b, double[] c, double[] d, Mat mat, double[][] uv) {
        double ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
        double vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
        double[] n = unit(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx);
        float shade = (float) (0.6 + 0.3 * Math.abs(n[1]) + 0.2 * Math.abs(n[2]) + 0.05 * Math.abs(n[0]));
        float r = Math.min(1, mat.r() * shade), g = Math.min(1, mat.g() * shade), bl = Math.min(1, mat.b() * shade);
        double[][] p = {a, b, c, d};
        for (int i = 0; i < 4; i++) {
            // 隣のマスがにじまないように、わずかに内側を使う
            float u = (float) ((mat.tile() % 4 + 0.01 + uv[i][0] * 0.98) / 4);
            float v = (float) ((mat.tile() / 4 + 0.01 + uv[i][1] * 0.98) / 2);
            out.vertex((float) p[i][0], (float) p[i][1], (float) p[i][2], u, v, r, g, bl);
        }
    }

    private static double[] unit(double x, double y, double z) {
        double len = Math.max(1e-9, Math.sqrt(x * x + y * y + z * z));
        return new double[] {x / len, y / len, z / len};
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double rand(int i, int salt) {
        double v = Math.sin(i * 127.1 + salt * 311.7 + 4.2) * 43758.5453;
        return v - Math.floor(v);
    }
}
