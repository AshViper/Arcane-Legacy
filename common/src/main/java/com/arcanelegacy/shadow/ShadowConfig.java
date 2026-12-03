package com.arcanelegacy.shadow;

import com.arcanelegacy.ArcaneLegacy;

/**
 * 影の軍団の設定（両ローダー共通）。各ローダーの設定ファイル（config/arcanelegacy-common.toml の [shadows]）を
 * 読み込み・再読み込みのたびに {@link #apply} で書き込む。読み込む前は既定値。
 */
public final class ShadowConfig {

    public static final boolean DEF_ENABLED = true;
    // 抱えられる影・同時に呼べる影の数に上限は無い（ユーザーの指定、2026-11-29）
    /** 倒した魔物の「影の残り火」が消えるまでの秒数 */
    public static final int DEF_REMNANT_SECONDS = 15;
    /** 1 つの残り火に抽出を試せる回数 */
    public static final int DEF_ATTEMPTS = 3;
    /** 経験値レベル 1 あたりの影の体力・攻撃力の上乗せ（0.02 = +2%） */
    public static final double DEF_POWER_PER_LEVEL = 0.02;
    /** 倒された影が再び呼べるようになるまでの秒数 */
    public static final int DEF_REFORM_SECONDS = 30;
    /** ボス（ダンジョンのボス・専用ボス・ウィザー・他の MOD のボス）からも抽出できるか */
    public static final boolean DEF_EXTRACT_BOSSES = true;

    public record Values(boolean enabled, int remnantSeconds, int attempts, double powerPerLevel, int reformSeconds,
                         boolean extractBosses) {
    }

    private static volatile Values values = defaults();

    private ShadowConfig() {
    }

    public static Values defaults() {
        return new Values(DEF_ENABLED, DEF_REMNANT_SECONDS, DEF_ATTEMPTS, DEF_POWER_PER_LEVEL, DEF_REFORM_SECONDS, DEF_EXTRACT_BOSSES);
    }

    public static void apply(Values v) {
        double power = Double.isNaN(v.powerPerLevel()) ? DEF_POWER_PER_LEVEL : Math.max(0, Math.min(1, v.powerPerLevel()));
        values = new Values(v.enabled(), Math.max(1, v.remnantSeconds()), Math.max(1, v.attempts()), power,
                Math.max(0, v.reformSeconds()), v.extractBosses());
        ArcaneLegacy.LOGGER.info("Shadow army config: enabled={} remnant={}s attempts={}",
                values.enabled(), values.remnantSeconds(), values.attempts());
    }

    public static Values get() {
        return values;
    }
}
