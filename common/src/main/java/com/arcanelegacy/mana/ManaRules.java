package com.arcanelegacy.mana;

/**
 * 魔力の数値ルール（MC 非依存）。値はプレイヤーの永続データ（getPersistentData）に保存する。
 */
public final class ManaRules {
    /** プレイヤーの永続データ内のキー */
    public static final String MANA_KEY = "arcanelegacy.mana";
    public static final int MAX_MANA = 100;
    /** この tick 数ごとに REGEN_AMOUNT 回復（10 tick ごと 1 → 毎秒 2） */
    public static final int REGEN_INTERVAL_TICKS = 10;
    public static final int REGEN_AMOUNT = 1;

    private ManaRules() {}

    public static int clamp(int mana) {
        return Math.max(0, Math.min(MAX_MANA, mana));
    }

    public static boolean shouldRegen(long gameTime) {
        return gameTime % REGEN_INTERVAL_TICKS == 0;
    }

    public static int regen(int current) {
        return clamp(current + REGEN_AMOUNT);
    }
}
