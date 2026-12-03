package com.arcanelegacy.spell;

/** 時間のスペルの数値（MC 非依存）。判定は各ローダーの magic/TimeHandler。 */
public final class TimeRules {
    /** 相手の永続データのキー（値は停止が解けるゲーム時間） */
    public static final String FROZEN_KEY = "arcanelegacy.frozenUntil";

    /** 時間停止: 範囲と止まる時間（tick） */
    public static final double STOP_RADIUS = 40.0;
    public static final int STOP_TICKS = 200;

    /** 時戻し: 戻れる時間（tick）と、位置・体力を記録する間隔 */
    public static final int REWIND_TICKS = 100;
    public static final int RECORD_INTERVAL = 5;
    /** 時戻しの追加回復量（これに ランクの強さ−1 を掛ける） */
    public static final float REWIND_BONUS_HEAL = 10F;

    /** 白黒の球が広がる時間と、解けるときに縮む時間（tick） */
    private static final double GRAY_GROW = 10, GRAY_SHRINK = 10;

    /** 白黒の球の半径。age は停止の時計が現れてからの tick、freeze は針が止まる時刻 */
    public static double grayRadius(double age, int duration, int freeze) {
        double grow = Math.max(0, Math.min(1, (age - freeze) / GRAY_GROW));
        double shrink = Math.max(0, Math.min(1, (duration - age) / GRAY_SHRINK));
        return STOP_RADIUS * (1 - (1 - grow) * (1 - grow)) * shrink;
    }

    private TimeRules() {}
}
