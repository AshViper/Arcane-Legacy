package com.arcanelegacy.shadow;

/**
 * 影の合成の画面の部品の位置（両ローダー共通。MC に依存しない）。
 *
 * <p>パネルの絵（textures/gui/fusion_panel.png、ChatGPT の元絵 docs/ui/fusion_panel_chatgpt.png を
 * tools/build_panel_gui.py で縮めたもの。配置の下絵は tools/gui_wireframes.py）の受け口に合わせた値。
 * 単位はパネルの単位（GUI の 1 倍で 1 画素。作業台 176x166 より一回り大きい）。テクスチャは {@link #TEXEL} 倍。
 *
 * <p>矩形は {x, y, 幅, 高さ}。
 */
public final class FusionLayout {

    public static final int WIDTH = 216;
    public static final int HEIGHT = 191;
    public static final int TEXEL = 2;

    public static final String PANEL_TEXTURE = "textures/gui/fusion_panel.png";
    /** 能力などの小物（4x4、1 マス 32 画素） */
    public static final String ICONS_TEXTURE = "textures/gui/fusion_icons.png";
    public static final int ICONS_SIZE = 128;
    public static final int ICON_CELL = 32;

    /** 小物の並び: 0〜11 は {@link ShadowTraits.Trait} の順、12 選んだ・13 ベース・14 呼び出し中・15 格上げ */
    public static final int ICON_CHECK = 12;
    public static final int ICON_BASE = 13;
    public static final int ICON_ACTIVE = 14;
    public static final int ICON_PROMOTE = 15;

    public static final int[] TITLE = {62, 39, 88, 9};
    /** ベースの魔物を立たせる窓（足もとは {@link #PEDESTAL_FEET}） */
    public static final int[] PEDESTAL = {24, 52, 57, 52};
    public static final int[] PEDESTAL_FEET = {52, 101};
    public static final int[] NAME = {18, 113, 68, 8};
    /** ベースの今の様子（格・段階・経験・基礎能力の上乗せ） */
    public static final int[] INFO = {20, 126, 66, 32};
    /** 合成後の見込み */
    public static final int[] RESULT = {94, 138, 102, 20};
    public static final int[] SAME_BUTTON = {33, 166, 45, 11};
    public static final int[] FUSE_BUTTON = {88, 167, 98, 11};
    public static final int[] SCROLL = {194, 57, 4, 73};

    /** 素材の受け口（5 列 x 4 行）。絵の受け口は等間隔でないので、列・行ごとの位置 */
    public static final int[] SLOT_X = {93, 113, 133, 154, 174};
    public static final int[] SLOT_Y = {57, 76, 95, 114};
    public static final int SLOT_W = 17;
    public static final int SLOT_H = 16;
    public static final int COLUMNS = SLOT_X.length;
    public static final int ROWS = SLOT_Y.length;

    private FusionLayout() {
    }

    public static int[] slot(int i) {
        return new int[]{SLOT_X[i % COLUMNS], SLOT_Y[i / COLUMNS], SLOT_W, SLOT_H};
    }

    public static int iconU(int i) {
        return (i % 4) * ICON_CELL;
    }

    public static int iconV(int i) {
        return (i / 4) * ICON_CELL;
    }

    public static boolean inside(int[] r, double x, double y) {
        return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3];
    }
}
