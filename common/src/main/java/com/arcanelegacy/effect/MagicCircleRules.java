package com.arcanelegacy.effect;

/**
 * 魔法陣演出のタイミングと見た目の計算（MC 非依存）。
 * 展開 → 詠唱時間（Spell.castTicks）の間そのまま → 魔法を放つ → 消えていく、の流れ。
 */
public final class MagicCircleRules {
    /** 展開しきるまでの tick */
    public static final int OPEN_TICKS = 6;
    /** 詠唱中（魔法陣展開〜発射）の終了時刻を入れるプレイヤー永続データのキー。この間は再詠唱できない */
    public static final String CASTING_UNTIL_KEY = "arcanelegacy.castingUntil";
    /** 魔法を放ってから魔法陣が消えるまでの tick */
    public static final int AFTER_TICKS = 14;
    /** 最後にフェードアウトする tick 数 */
    public static final int FADE_TICKS = 8;
    /** 術者の目からの距離（ブロック） */
    public static final double DISTANCE = 1.3;
    /** 半径（ブロック） */
    public static final float RADIUS = 1.1F;
    /** 回転速度（度/tick） */
    public static final float SPIN_DEG_PER_TICK = 6F;

    private MagicCircleRules() {}

    /** 魔法の規模 1..4（消費魔力で決める）。大きいほど魔法陣が複雑になる */
    public static int tier(int manaCost) {
        if (manaCost >= 70) return 4;
        if (manaCost >= 45) return 3;
        if (manaCost >= 30) return 2;
        return 1;
    }

    /** 規模ごとの半径。目の前に立てる陣は視界をふさがないよう控えめに広げる */
    public static float radius(int tier, boolean ground) {
        return RADIUS * (1F + (tier - 1) * (ground ? 0.45F : 0.12F));
    }

    /** 詠唱の進みに合わせて飾りが順に現れる。start（詠唱時間に対する割合）から現れる度合い 0..1 */
    public static float reveal(float age, int releaseTick, float start) {
        float t = (age - releaseTick * start) / Math.max(2F, releaseTick * 0.2F);
        return Math.max(0F, Math.min(1F, t));
    }

    /** 大きさ 0..1。展開中は ease-out で広がり、放った瞬間に少し膨らむ。 */
    public static float scale(float age, int releaseTick) {
        if (age < OPEN_TICKS) {
            float t = age / OPEN_TICKS;
            return 1 - (1 - t) * (1 - t) * (1 - t);
        }
        if (age < releaseTick) return 1F;
        float since = age - releaseTick;
        return 1 + 0.15F * (float) Math.exp(-since * 0.5) * (float) Math.sin(Math.min(since, Math.PI));
    }

    /** 不透明度 0..1 */
    public static float alpha(float age, int releaseTick) {
        float fadeStart = releaseTick + AFTER_TICKS - FADE_TICKS;
        if (age <= fadeStart) return Math.min(1F, age / 2F + 0.3F);
        return Math.max(0F, 1F - (age - fadeStart) / FADE_TICKS);
    }
}
