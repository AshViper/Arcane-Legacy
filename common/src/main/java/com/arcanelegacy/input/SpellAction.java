package com.arcanelegacy.input;

/** キー操作でクライアントからサーバーへ送る要求（MC 非依存）。 */
public enum SpellAction {
    /** 選択中のスペルを発動 */
    CAST,
    /** 次のスペルに切り替え */
    NEXT_SPELL;

    private static final SpellAction[] VALUES = values();

    public static SpellAction byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : CAST;
    }
}
