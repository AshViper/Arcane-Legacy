package com.arcanelegacy.spell;

/** プロミネンス（火の自己強化）の数値（MC 非依存）。 */
public final class ProminenceRules {
    /** 効果時間（tick）。30 秒 */
    public static final int DURATION_TICKS = 600;
    /** 攻撃力の加算値（攻撃力上昇 I 相当） */
    public static final double ATTACK_BONUS = 3.0;
    /** 移動速度の倍率加算（移動速度上昇 II 相当、+40%） */
    public static final double SPEED_BONUS = 0.4;
    /** 状態異常アイコン・パーティクルの色 */
    public static final int EFFECT_COLOR = 0xFF6A10;
    /** 炎をまとう演出の終了時刻を入れるプレイヤー永続データのキー */
    public static final String AURA_UNTIL_KEY = "arcanelegacy.prominenceUntil";

    /** 効果中は火属性スペルのクールダウンをこの倍率にする（10% 短縮） */
    public static final double FIRE_COOLDOWN_MULTIPLIER = 0.9;

    private ProminenceRules() {}

    /** 効果中の火属性スペルのクールダウン（tick） */
    public static int cooldownFor(Spell spell, boolean prominenceActive) {
        if (!prominenceActive || spell.element() != Element.FIRE) return spell.cooldownTicks();
        return (int) Math.round(spell.cooldownTicks() * FIRE_COOLDOWN_MULTIPLIER);
    }

    /** 体のまわりを螺旋状に昇る炎の、k 番目の粒の角度（ラジアン） */
    public static double flameAngle(long gameTime, int k, int count) {
        return gameTime * 0.45 + k * (Math.PI * 2 / count);
    }

    /** 体のまわりを昇る炎の高さ（0..1、体の高さに対する割合） */
    public static double flameHeight(long gameTime, int k) {
        return ((gameTime + k * 7) % 20) / 20.0;
    }
}
