package com.arcanelegacy.fx;

import com.arcanelegacy.spell.Element;

import java.util.Locale;

/**
 * 魔法の粒子の絵の種類（MC 非依存）。属性ごとに 12 種類あり、パーティクル ID は "&lt;属性&gt;_&lt;種類&gt;"（例: fire_burst）。
 * 絵は tools/make_magic_fx.py が ChatGPT のシート（tools/art/magic_fx/&lt;属性&gt;_sheet.png、4x3）から切り出す。
 * 並びはシートのマスの読み順と同じ。属性ごとの絵の中身（火なら火の粉、水なら水滴…）はシート側で描き分ける。
 *
 * <p>{@link #placed()} の種類はその場に置いて描く粒子で、速度の代わりに (vx = 大きさ, vy = 寿命 tick) を受け取る。
 */
public enum FxSprite {
    /** 弾の芯・閃光（火球／水球／プラズマ球／生命の球／太陽球／虚無の球） */
    CORE(true),
    /** 小さな粒（火の粉／水滴／火花／葉／光の粒／影の欠片） */
    MOTE(false),
    /** 小さな粒の別種（火花／泡／ジグザグの火花／花びら／小さな星／紫の火の粉） */
    SPARK(false),
    /** 立ち昇る形（炎の舌／水しぶきの冠／放電／蔓／羽根／影の触手） */
    FLAME(false),
    /** 放射状の爆発 */
    BURST(true),
    /** 地面に寝かせて広がる輪 */
    SHOCKWAVE(true),
    /** 地面に寝かせる小さな紋章 */
    SIGIL(true),
    /** 縦長の柱（火柱／水柱／稲妻／蔓の柱／光の柱／影の鎖） */
    PILLAR(true),
    /** 回りながら流れる三日月の弧 */
    WISP(false),
    /** 四芒星のきらめき */
    TWINKLE(false),
    /** 上向きの細長い筋 */
    STREAK(false),
    /** 光る雲・もや */
    CLOUD(false),
    /** その場に置く大きな煙の塊（炎の色から黒煙へ冷めながら膨らむ）。絵は CLOUD と同じ */
    PUFF(true);

    private final boolean placed;

    FxSprite(boolean placed) {
        this.placed = placed;
    }

    /** その場に置く粒子（速度の代わりに大きさ・寿命を送る） */
    public boolean placed() {
        return placed;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static String id(Element element, FxSprite sprite) {
        return element.name().toLowerCase(Locale.ROOT) + "_" + sprite.key();
    }
}
