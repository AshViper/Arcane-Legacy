package com.arcanelegacy.spell;

import java.util.ArrayList;
import java.util.List;

/**
 * 汎用の発動処理（各ローダーの magic/ArtCaster）で動くスペルの中身（MC 非依存）。
 *
 * @param shape    当て方
 * @param range    狙える距離・突進する距離
 * @param radius   効果範囲の半径
 * @param damage   ダメージ（陣は {@link #ZONE_INTERVAL} ごと）
 * @param heal     回復量（SELF は即時、陣は {@link #ZONE_INTERVAL} ごと）
 * @param duration 陣・仕掛けが残る時間、召喚時間（tick）
 * @param count    CHAIN の連鎖数、CLUSTER の爆発数、SUMMON の体数
 * @param burn     燃焼させる秒数
 * @param push     外向きの吹き飛ばし（負なら引き寄せ）
 * @param lift     打ち上げの速さ
 * @param statuses 付ける効果（SELF は自分、それ以外は当てた相手）
 * @param allies   展開型の領域の中で、自分と味方に掛け続ける効果（FIELD 以外は空）
 * @param summon   呼び出すもの（SUMMON 以外は null）
 * @param power    ランクの強さ（定義はコモンの 1）
 */
public record ArtSpell(Shape shape, double range, double radius, float damage, float heal, int duration, int count,
                       int burn, double push, double lift, List<Status> statuses, Summon summon,
                       List<Status> allies, float power) {
    public enum Shape {
        /** 自分に効果 */
        SELF,
        /** 前方の扇形 */
        CONE,
        /** 視線の直線上を貫く */
        LINE,
        /** 狙った地点を一撃 */
        STRIKE,
        /** 相手から相手へ連鎖 */
        CHAIN,
        /** 前へ突進して通り道を攻撃 */
        DASH,
        /** 自分の足元に陣を残す */
        ZONE_SELF,
        /** 狙った地点に陣を残す */
        ZONE_AIM,
        /** 狙った地点に仕掛け、敵が踏むと爆発 */
        MINE,
        /** 狙った地点のまわりで次々に爆発 */
        CLUSTER,
        /** 狙った地点の上にブラックホールを作る（entity/BlackHoleEntity が動かす） */
        BLACK_HOLE,
        /** 狙った地点に重圧のエリアを残し、中の敵を地面に押さえつけて動けなくする（ダメージは展開時の1回） */
        PRESS,
        /** 狙った地点へ空から隕石を落とす（entity/MeteorEntity が動かす） */
        METEOR,
        /** 召喚 */
        SUMMON,
        /** 自分を中心に属性の領域を展開する（1人1つ、張り直すと前の領域は消える） */
        FIELD
    }

    public enum Effect { SPEED, HASTE, SLOW, RESISTANCE, POISON, WEAKNESS, REGEN, WITHER, BLINDNESS, JUMP, SLOW_FALLING }

    public record Status(Effect effect, int ticks, int amplifier) {}

    public enum Summon { WOLF, SKELETON, VEX, GOLEM }

    /** 陣が効果を出す間隔 */
    public static final int ZONE_INTERVAL = 10;
    /** 同時に出せる召喚獣の上限（超えたら古いものから消える） */
    public static final int MAX_SUMMONS = 6;

    /** 領域の中の味方に掛ける効果の長さ（外に出るとすぐ切れる） */
    public static final int FIELD_BUFF_TICKS = 40;
    /** 爆裂領域が一度に起こす爆発の数と、爆発1つの半径 */
    public static final int FIELD_BLASTS = 2;
    public static final double FIELD_BLAST_RADIUS = 2.5;

    /** ランクの強さを反映する：ダメージ・回復量・付ける効果の時間 */
    public ArtSpell scaled(SpellRank rank) {
        List<Status> longer = statuses.stream()
                .map(s -> new Status(s.effect(), rank.scaleTicks(s.ticks()), s.amplifier())).toList();
        return new ArtSpell(shape, range, radius, rank.scale(damage), rank.scale(heal), duration, count, burn, push, lift,
                longer, summon, allies, rank.power());
    }

    static Builder of(Shape shape) {
        return new Builder(shape);
    }

    static final class Builder {
        private final Shape shape;
        private double range = 24, radius = 3, push, lift;
        private float damage, heal;
        private int duration, count = 1, burn;
        private final List<Status> statuses = new ArrayList<>();
        private Summon summon;
        private final List<Status> allies = new ArrayList<>();

        private Builder(Shape shape) {
            this.shape = shape;
        }

        Builder range(double v) { range = v; return this; }
        Builder radius(double v) { radius = v; return this; }
        Builder damage(float v) { damage = v; return this; }
        Builder heal(float v) { heal = v; return this; }
        Builder duration(int v) { duration = v; return this; }
        Builder count(int v) { count = v; return this; }
        Builder burn(int v) { burn = v; return this; }
        Builder push(double v) { push = v; return this; }
        Builder lift(double v) { lift = v; return this; }
        Builder status(Effect e, int ticks, int amplifier) { statuses.add(new Status(e, ticks, amplifier)); return this; }
        Builder ally(Effect e, int amplifier) { allies.add(new Status(e, FIELD_BUFF_TICKS, amplifier)); return this; }
        Builder summon(Summon v, int n, int ticks) { summon = v; count = n; duration = ticks; return this; }

        ArtSpell build() {
            return new ArtSpell(shape, range, radius, damage, heal, duration, count, burn, push, lift,
                    List.copyOf(statuses), summon, List.copyOf(allies), 1F);
        }
    }
}
