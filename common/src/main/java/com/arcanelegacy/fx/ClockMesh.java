package com.arcanelegacy.fx;

/**
 * 時間の魔法の時計の形と動き（MC 非依存）。両ローダーの ClockRenderer が加算合成の四角形として描く。
 * 文字盤の座標は u = 右、v = 12 時の方向。角度は 12 時から時計回り。
 */
public final class ClockMesh {
    /** 時計の使い道。針の動き方が変わる */
    public enum Kind {
        /** 時間停止: 針が猛烈に回って 12 時で叩きつけられるように止まる。解ける直前にまた動き出す */
        STOP,
        /** 時戻し: 反時計回りに巻き戻り、だんだん遅くなる */
        REWIND,
        /** クロックアップ: 術者の足元で針が高速回転する */
        HASTE,
        /** 停滞の陣: 秒針が重く、引っかかりながら進む */
        STASIS,
        /** 時の風化: 相手の上に立つ時計の針が加速し、砕け散る */
        DECAY,
        /** 刻界領域: 地面と天の大時計、歯車、まわりを巡る小時計 */
        DOMAIN,
        /** 重圧のエリア: 時計ではなく下向きの重力（{@link PressMesh}）。同じ演出エンティティを借りる */
        PRESS
    }

    /** {@link Kind#STOP} の針が止まる時刻と、{@link Kind#DECAY} の砕ける時間（tick） */
    public static final int FREEZE_TICK = 14, SHATTER_TICKS = 12;
    /** 刻界の天の時計の高さ */
    private static final double SKY = 7.0;
    private static final double TAU = Math.PI * 2;

    private static final float[] GOLD = {1.0F, 0.78F, 0.36F};
    private static final float[] PINK = {1.0F, 0.42F, 0.75F};
    private static final float[] PALE = {1.0F, 0.92F, 0.96F};
    private static final float[] VIOLET = {0.62F, 0.34F, 1.0F};

    private static final String[] ROMAN =
            {"XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"};

    private ClockMesh() {}

    /**
     * 時計 1 つ分を描く。座標は演出の中心が原点（y が上）。
     * {@link Kind#DECAY} は縦の板（u = x, v = y）なので、呼ぶ側でカメラへ向けて回しておく。
     */
    public static void draw(BlackHoleMesh.Out out, Kind kind, double age, int duration, double radius) {
        double left = duration - age;
        if (left <= 0) return;
        if (kind == Kind.PRESS) {
            PressMesh.draw(out, age, duration, radius);
            return;
        }
        double grow = Math.min(1, age / 8);
        grow = 1 - (1 - grow) * (1 - grow) * (1 - grow);
        double fade = Math.min(1, left / 10) * Math.min(1, age / 4);
        double r = radius * (0.3 + 0.7 * grow);
        switch (kind) {
            case STOP -> stop(out, age, duration, r, fade);
            case REWIND -> {
                // 巻き戻し: 速く始まって、ゆっくり収まる
                double t = age / duration;
                double turn = -TAU * 6 * (1 - Math.pow(1 - t, 3));
                Plane p = new Plane(out, 0, 0.06, 0, false, 0);
                face(p, r, fade, PINK, turn * 0.15);
                hands(p, r, turn / 12, turn, turn * 3, fade);
                // 外へ広がらず中心へ縮む輪
                for (int i = 0; i < 3; i++) {
                    double k = 1 - ((age / 14.0 + i / 3.0) % 1);
                    p.ring(r * (0.2 + k), r * (0.23 + k), PALE, fade * 0.35 * (1 - k));
                }
            }
            case HASTE -> {
                // 長く残るので薄めにする
                double a = fade * (age < 30 ? 0.85 : 0.4);
                Plane p = new Plane(out, 0, 0.06, 0, false, 0);
                face(p, r, a, GOLD, age * 0.05);
                hands(p, r, age * 0.07, age * 0.55, age * 1.3, a);
                p.gear(0, 0, r * 0.42, 10, age * 0.3, PINK, a * 0.5);
            }
            case STASIS -> {
                // 1 秒半ごとに、重そうに 1 目盛りだけ進もうとして戻る
                double beat = (age % 30) / 30.0;
                double creep = Math.floor(age / 30) * TAU / 60 + (beat < 0.15 ? Math.sin(beat / 0.15 * Math.PI / 2) * TAU / 45
                        : beat < 0.3 ? TAU / 45 - (beat - 0.15) / 0.15 * (TAU / 45 - TAU / 60) : TAU / 60);
                Plane p = new Plane(out, 0, 0.06, 0, false, 0);
                face(p, r, fade * 0.8, VIOLET, 0);
                hands(p, r, -TAU / 6, TAU / 6, creep, fade * 0.8);
                for (int i = 1; i <= 3; i++) {
                    double k = (i / 4.0 + age * 0.002) % 1;
                    p.ring(r * k, r * k + 0.03, PALE, fade * 0.25);
                }
            }
            case DECAY -> {
                double shatter = Math.max(0, (SHATTER_TICKS - left) / SHATTER_TICKS);
                // 針はどんどん加速する
                double turn = age * age * 0.025;
                Plane p = new Plane(out, 0, 0, 0, true, shatter);
                double a = Math.min(1, age / 4) * (1 - shatter * shatter);
                face(p, r, a, PINK, -turn * 0.1);
                hands(p, r, turn / 12, turn, turn * 4, a);
            }
            case DOMAIN -> domain(out, age, r, fade);
        }
    }

    private static void stop(BlackHoleMesh.Out out, double age, int duration, double r, double fade) {
        double left = duration - age;
        double turn;
        if (age < FREEZE_TICK) {
            double t = age / FREEZE_TICK;
            turn = TAU * 4 * t * t;
        } else if (left < 10) {
            turn = (10 - left) * 0.05;
        } else {
            turn = 0;
        }
        // 止まった瞬間の震えと閃き
        double since = age - FREEZE_TICK;
        double hit = since >= 0 && since < 10 ? 1 - since / 10 : 0;
        double shake = hit * Math.sin(since * 4) * 0.05;
        Plane ground = new Plane(out, 0, 0.07, 0, false, 0);
        face(ground, r, fade * (0.8 + 0.2 * hit), PINK, turn * 0.1);
        hands(ground, r, turn / 12 + shake, turn + shake, turn * 2 + shake, fade);
        Plane sky = new Plane(out, 0, Math.max(SKY, r * 0.35), 0, false, 0);
        face(sky, r * 0.55, fade * 0.7, GOLD, -turn * 0.2);
        hands(sky, r * 0.55, turn / 12 - shake, turn - shake, turn * 2 - shake, fade * 0.8);
        if (hit > 0) {
            double w = r * (1 - hit * hit);
            ground.ring(w, w + 0.35, PALE, hit);
        }
    }

    private static void domain(BlackHoleMesh.Out out, double age, double r, double fade) {
        // 秒針は 1 秒ごとにカチッと進む（少し行きすぎて戻る）
        double inSecond = Math.min(1, (age % 20) / 4);
        double second = (Math.floor(age / 20) + inSecond + Math.sin(inSecond * Math.PI) * 0.25) * TAU / 60 * 5;
        Plane ground = new Plane(out, 0, 0.07, 0, false, 0);
        face(ground, r, fade, PINK, age * 0.004);
        hands(ground, r, age * 0.004, age * 0.045, second, fade);
        // 噛み合って回る歯車
        ground.gear(r * 0.34, r * 0.18, r * 0.2, 16, age * 0.04, GOLD, fade * 0.55);
        ground.gear(-r * 0.27, -r * 0.28, r * 0.26, 20, -age * 0.032, VIOLET, fade * 0.55);
        ground.gear(-r * 0.3, r * 0.3, r * 0.13, 10, age * 0.065, GOLD, fade * 0.5);

        Plane sky = new Plane(out, 0, SKY, 0, false, 0);
        face(sky, r * 0.6, fade * 0.75, GOLD, -age * 0.008);
        hands(sky, r * 0.6, -age * 0.004, -age * 0.045, -second, fade * 0.8);
        sky.gear(0, 0, r * 0.75, 40, age * 0.01, VIOLET, fade * 0.35);

        // 領域のふちを巡る、立った小時計
        for (int i = 0; i < 6; i++) {
            double a = TAU * i / 6 + age * 0.012;
            Plane small = new Plane(out, Math.sin(a) * r, 2.2 + Math.sin(age * 0.07 + i * 1.7) * 0.4, -Math.cos(a) * r, true, 0);
            // 面を中心へ向ける
            small.turn(-a);
            double spin = (i % 2 == 0 ? 1 : -1) * age * (0.08 + 0.03 * i);
            face(small, 0.9, fade * 0.7, i % 2 == 0 ? PINK : GOLD, spin * 0.1);
            hands(small, 0.9, spin / 12, spin, spin * 3, fade * 0.8);
        }
    }

    /** 文字盤: 二重の外枠、60 の目盛り、ローマ数字、内側の歯車の輪 */
    private static void face(Plane p, double r, double alpha, float[] color, double gearTurn) {
        p.ring(r * 0.98, r, color, alpha);
        p.ring(r * 0.93, r * 0.94, color, alpha * 0.7);
        p.ring(r * 0.66, r * 0.67, color, alpha * 0.6);
        for (int i = 0; i < 60; i++) {
            double a = TAU * i / 60;
            boolean hour = i % 5 == 0;
            double from = r * (hour ? 0.86 : 0.90);
            p.line(Math.sin(a) * from, Math.cos(a) * from, Math.sin(a) * r * 0.93, Math.cos(a) * r * 0.93,
                    r * (hour ? 0.016 : 0.005), PALE, alpha * (hour ? 0.9 : 0.55));
        }
        for (int i = 0; i < 12; i++) numeral(p, ROMAN[i], TAU * i / 12, r * 0.765, r * 0.12, color, alpha);
        p.gear(0, 0, r * 0.30, 12, gearTurn, color, alpha * 0.45);
    }

    /** 数字は外側を上にして放射状に並べる */
    private static void numeral(Plane p, String text, double angle, double dist, double height, float[] color, double alpha) {
        double total = 0;
        for (char c : text.toCharArray()) total += glyphWidth(c);
        double x = -total * height / 2;
        for (char c : text.toCharArray()) {
            double w = glyphWidth(c) * height, mid = x + w / 2, half = w * 0.32, h = height / 2;
            switch (c) {
                case 'I' -> stroke(p, angle, dist, mid, -h, mid, h, height, color, alpha);
                case 'V' -> {
                    stroke(p, angle, dist, mid - half, h, mid, -h, height, color, alpha);
                    stroke(p, angle, dist, mid, -h, mid + half, h, height, color, alpha);
                }
                default -> {
                    stroke(p, angle, dist, mid - half, -h, mid + half, h, height, color, alpha);
                    stroke(p, angle, dist, mid - half, h, mid + half, -h, height, color, alpha);
                }
            }
            x += w;
        }
    }

    private static double glyphWidth(char c) {
        return c == 'I' ? 0.3 : 0.7;
    }

    private static void stroke(Plane p, double angle, double dist, double x0, double y0, double x1, double y1,
                               double height, float[] color, double alpha) {
        double s = Math.sin(angle), c = Math.cos(angle);
        double d0 = dist + y0, d1 = dist + y1;
        p.line(s * d0 + c * x0, c * d0 - s * x0, s * d1 + c * x1, c * d1 - s * x1, height * 0.11, color, alpha);
    }

    private static void hands(Plane p, double r, double hour, double minute, double second, double alpha) {
        hand(p, hour, r * 0.48, r * 0.055, GOLD, alpha);
        hand(p, minute, r * 0.72, r * 0.036, PALE, alpha);
        hand(p, second, r * 0.88, r * 0.010, PINK, alpha);
        // 秒針の残像
        for (int i = 1; i <= 3; i++) hand(p, second - i * 0.045, r * 0.88, r * 0.006, PINK, alpha * (0.4 - i * 0.1));
        p.ring(0, r * 0.05, PALE, alpha);
    }

    /** 根元が太く先がとがった針。反対側に短い尾がある */
    private static void hand(Plane p, double angle, double length, double width, float[] color, double alpha) {
        double s = Math.sin(angle), c = Math.cos(angle);
        double tail = length * 0.18;
        p.quad(-s * tail, -c * tail, c * width, -s * width, s * length, c * length, -c * width, s * width, color, alpha);
    }

    /** 文字盤を置く面 */
    private static final class Plane {
        private final BlackHoleMesh.Out out;
        private final double x, y, z, shatter;
        private final boolean upright;
        private double cos = 1, sin = 0;
        /** 重なった四角形がちらつかないよう、少しずつ浮かせる */
        private double layer;

        private Plane(BlackHoleMesh.Out out, double x, double y, double z, boolean upright, double shatter) {
            this.out = out;
            this.x = x;
            this.y = y;
            this.z = z;
            this.upright = upright;
            this.shatter = shatter;
        }

        /** 縦の面の向きを Y 軸まわりに回す */
        void turn(double yaw) {
            cos = Math.cos(yaw);
            sin = Math.sin(yaw);
        }

        void quad(double u0, double v0, double u1, double v1, double u2, double v2, double u3, double v3,
                  float[] color, double alpha) {
            float a = (float) Math.max(0, Math.min(1, alpha));
            if (a <= 0.004F) return;
            double du = 0, dv = 0;
            if (shatter > 0) {
                // 破片は中心から外へ、少し落ちながら飛ぶ
                double cu = (u0 + u1 + u2 + u3) / 4, cv = (v0 + v1 + v2 + v3) / 4;
                double jitter = Math.abs(Math.sin(cu * 91.7 + cv * 47.3));
                du = cu * shatter * (0.5 + jitter * 1.5);
                dv = cv * shatter * (0.5 + jitter * 1.5) - shatter * shatter * jitter;
            }
            layer = (layer + 1) % 12;
            double lift = layer * 0.0015;
            // 加算合成の型は裏面を捨てるので、両方の向きで出す
            vertex(u0 + du, v0 + dv, lift, color, a);
            vertex(u1 + du, v1 + dv, lift, color, a);
            vertex(u2 + du, v2 + dv, lift, color, a);
            vertex(u3 + du, v3 + dv, lift, color, a);
            vertex(u3 + du, v3 + dv, lift, color, a);
            vertex(u2 + du, v2 + dv, lift, color, a);
            vertex(u1 + du, v1 + dv, lift, color, a);
            vertex(u0 + du, v0 + dv, lift, color, a);
        }

        private void vertex(double u, double v, double lift, float[] c, float a) {
            double px, py, pz;
            if (upright) {
                px = u * cos + lift * sin;
                py = v;
                pz = -u * sin + lift * cos;
            } else {
                px = u;
                py = lift;
                pz = -v;
            }
            out.vertex((float) (x + px), (float) (y + py), (float) (z + pz), c[0], c[1], c[2], a);
        }

        void line(double u0, double v0, double u1, double v1, double width, float[] color, double alpha) {
            double du = u1 - u0, dv = v1 - v0, len = Math.max(1e-6, Math.sqrt(du * du + dv * dv));
            double nu = -dv / len * width, nv = du / len * width;
            quad(u0 + nu, v0 + nv, u1 + nu, v1 + nv, u1 - nu, v1 - nv, u0 - nu, v0 - nv, color, alpha);
        }

        void ring(double r0, double r1, float[] color, double alpha) {
            arc(0, 0, r0, r1, color, alpha);
        }

        private void arc(double cu, double cv, double r0, double r1, float[] color, double alpha) {
            int n = 64;
            for (int i = 0; i < n; i++) {
                double a = TAU * i / n, b = TAU * (i + 1) / n;
                quad(cu + Math.sin(a) * r0, cv + Math.cos(a) * r0, cu + Math.sin(a) * r1, cv + Math.cos(a) * r1,
                        cu + Math.sin(b) * r1, cv + Math.cos(b) * r1, cu + Math.sin(b) * r0, cv + Math.cos(b) * r0,
                        color, alpha);
            }
        }

        /** 歯車の線画: 歯のついた輪と 4 本の腕 */
        void gear(double cu, double cv, double r, int teeth, double turn, float[] color, double alpha) {
            arc(cu, cv, r * 0.82, r * 0.88, color, alpha);
            arc(cu, cv, r * 0.18, r * 0.24, color, alpha);
            for (int i = 0; i < teeth; i++) {
                double a = turn + TAU * i / teeth, w = TAU / teeth * 0.28;
                quad(cu + Math.sin(a - w) * r * 0.88, cv + Math.cos(a - w) * r * 0.88,
                        cu + Math.sin(a - w * 0.6) * r, cv + Math.cos(a - w * 0.6) * r,
                        cu + Math.sin(a + w * 0.6) * r, cv + Math.cos(a + w * 0.6) * r,
                        cu + Math.sin(a + w) * r * 0.88, cv + Math.cos(a + w) * r * 0.88, color, alpha);
            }
            for (int i = 0; i < 4; i++) {
                double a = turn + TAU * i / 4;
                line(cu + Math.sin(a) * r * 0.24, cv + Math.cos(a) * r * 0.24,
                        cu + Math.sin(a) * r * 0.82, cv + Math.cos(a) * r * 0.82, r * 0.025, color, alpha);
            }
        }
    }
}
