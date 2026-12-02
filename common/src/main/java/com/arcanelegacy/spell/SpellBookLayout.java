package com.arcanelegacy.spell;

/** 魔導書スクリーンのマス配置（両ローダーのメニューと画面で共有。背景画像 gui/spell_book.png もこの座標に合わせる）。 */
public final class SpellBookLayout {
    /** GUI の大きさ（ピクセル）。背景画像は 2 倍（352×332）で持つ。 */
    public static final int WIDTH = 176;
    public static final int HEIGHT = 204;
    public static final int TEXTURE_WIDTH = 352;
    public static final int TEXTURE_HEIGHT = 408;

    public static final int COLUMNS = 4;
    public static final int SPACING = 22;
    /** 1つ目のスペルマスの左上（アイテム描画位置） */
    public static final int SPELL_X = 47;
    public static final int SPELL_Y = 34;

    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 114;
    public static final int HOTBAR_Y = 172;
    public static final int INVENTORY_LABEL_Y = 102;
    public static final int TITLE_Y = 16;

    private SpellBookLayout() {}

    public static int spellX(int index) {
        return SPELL_X + (index % COLUMNS) * SPACING;
    }

    public static int spellY(int index) {
        return SPELL_Y + (index / COLUMNS) * SPACING;
    }
}
