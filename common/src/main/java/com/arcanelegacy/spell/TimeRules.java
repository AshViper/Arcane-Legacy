package com.arcanelegacy.spell;

/** 時間のスペルの数値（MC 非依存）。判定は各ローダーの magic/TimeHandler。 */
public final class TimeRules {
    /** 相手の永続データのキー（値は停止が解けるゲーム時間） */
    public static final String FROZEN_KEY = "arcanelegacy.frozenUntil";

    /** 時間停止: 範囲と止まる時間（tick） */
    public static final double STOP_RADIUS = 10.0;
    public static final int STOP_TICKS = 100;

    /** 時戻し: 戻れる時間（tick）と、位置・体力を記録する間隔 */
    public static final int REWIND_TICKS = 100;
    public static final int RECORD_INTERVAL = 5;

    private TimeRules() {}
}
