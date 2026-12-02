package com.arcanelegacy.mana;

/** クライアント側で表示する魔力（サーバーから同期される。MC 非依存） */
public final class ClientMana {
    private static int mana = ManaRules.MAX_MANA;
    private static int max = ManaRules.MAX_MANA;

    private ClientMana() {}

    public static void set(int value, int maxValue) {
        mana = value;
        max = Math.max(1, maxValue);
    }

    public static int mana() {
        return mana;
    }

    public static int max() {
        return max;
    }

    /** 0..1 */
    public static float ratio() {
        return Math.max(0F, Math.min(1F, mana / (float) max));
    }
}
