package com.arcanelegacy.spell;

/** 重圧のエリアの数値（MC 非依存）。判定は各ローダーの magic/ArtCaster と magic/PressHandler。 */
public final class PressRules {
    /** 相手の永続データのキー（値は押さえつけが解けるゲーム時間） */
    public static final String PINNED_KEY = "arcanelegacy.pinnedUntil";
    /** 押さえつける下向きの速さ */
    public static final double DOWN_SPEED = 0.6;
    /** 歩けなくする鈍足の強さ（7 段階目以上で移動速度が 0 になる） */
    public static final int SLOW_AMPLIFIER = 9;

    private PressRules() {}
}
