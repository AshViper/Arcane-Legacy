package com.arcanelegacy.spell;

/** アクアヴェール（水の自己強化）の数値（MC 非依存）。 */
public final class AquaVeilRules {
    /** 効果時間（tick）。30 秒 */
    public static final int DURATION_TICKS = 600;
    /** 再生の間隔（tick）。再生 I と同じ 50 tick ごとに 1 回復 */
    public static final int REGEN_INTERVAL = 50;
    public static final float REGEN_AMOUNT = 1.0F;
    /** 泳ぐ速さの倍率加算（イルカの好意相当、+100%） */
    public static final double SWIM_SPEED_BONUS = 1.0;
    /** 状態異常アイコン・パーティクルの色 */
    public static final int EFFECT_COLOR = 0x3A8CFF;
    /** 水をまとう演出の終了時刻を入れるプレイヤー永続データのキー */
    public static final String AURA_UNTIL_KEY = "arcanelegacy.aquaVeilUntil";

    /** 効果中は水属性スペルのクールダウンをこの倍率にする（10% 短縮） */
    public static final double WATER_COOLDOWN_MULTIPLIER = 0.9;

    private AquaVeilRules() {}

    /** 効果中の水属性スペルのクールダウン（tick）。base は他の補正を掛けたあとの値 */
    public static int cooldownFor(Spell spell, int base, boolean aquaVeilActive) {
        if (!aquaVeilActive || spell.element() != Element.WATER) return base;
        return (int) Math.round(base * WATER_COOLDOWN_MULTIPLIER);
    }

    /** 体のまわりを螺旋状に降りる水滴の、k 番目の粒の角度（ラジアン） */
    public static double dropAngle(long gameTime, int k, int count) {
        return -gameTime * 0.35 + k * (Math.PI * 2 / count);
    }

    /** 体のまわりを降りる水滴の高さ（0..1、体の高さに対する割合） */
    public static double dropHeight(long gameTime, int k) {
        return 1.0 - ((gameTime + k * 7) % 24) / 24.0;
    }
}
