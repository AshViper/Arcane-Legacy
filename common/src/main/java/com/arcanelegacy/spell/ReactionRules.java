package com.arcanelegacy.spell;

/**
 * 属性の反応の数値（MC 非依存）。魔法を当てた相手に短い間「状態」が残り、次の属性が反応する。
 * 判定は各ローダーの magic/Reactions。
 */
public final class ReactionRules {
    /** 相手の永続データのキー（値は状態が切れるゲーム時間） */
    public static final String WET_KEY = "arcanelegacy.wetUntil";
    public static final String DARK_KEY = "arcanelegacy.darkUntil";
    public static final String LAUNCHED_KEY = "arcanelegacy.launchedUntil";

    /** 濡れ・闇の印が残る時間（tick） */
    public static final int MARK_TICKS = 120;
    /** 打ち上げられた扱いが残る時間（tick） */
    public static final int LAUNCHED_TICKS = 60;

    /** 感電（濡れ + 雷）: 本人の倍率、濡れた周りの相手への範囲とダメージ */
    public static final float SHOCK_MULTIPLIER = 1.5F;
    public static final double SHOCK_RADIUS = 5.0;
    public static final float SHOCK_SPREAD_DAMAGE = 5.0F;

    /** 蒸気（濡れ + 火）: 周りの視界と足を奪う */
    public static final double STEAM_RADIUS = 4.0;
    public static final int STEAM_TICKS = 60;

    /** 延焼（炎上 + 風） */
    public static final double SPREAD_RADIUS = 4.0;
    public static final int SPREAD_BURN_SECONDS = 5;

    /** 空中爆破（打ち上げ中 + 爆発） */
    public static final float AIRBURST_MULTIPLIER = 2.0F;

    /** 浄化（闇の印 + 光） */
    public static final float PURIFY_MULTIPLIER = 2.0F;
    public static final double PURIFY_RADIUS = 3.0;
    public static final float PURIFY_SPLASH_DAMAGE = 6.0F;

    /** 燃えている相手への火属性ダメージの倍率 */
    public static final float BURNING_FIRE_MULTIPLIER = 1.25F;

    private ReactionRules() {}
}
