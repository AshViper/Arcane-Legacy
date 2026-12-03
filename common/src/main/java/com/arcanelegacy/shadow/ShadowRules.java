package com.arcanelegacy.shadow;

/**
 * 影の軍団の決まり（Minecraft を参照しない数式だけ）。
 *
 * <p>流れ: 影の刻印を持った人（またはその人の影）が魔物を倒すと、その場に「影の残り火」が少しのあいだ残る。
 * 刻印を使うと抽出を試み、成功すればその魔物が影として軍団に加わる。影はいつでも呼び出し・戻せる。
 * 倒された影は消えずに、しばらくすると再び呼べる。
 */
public final class ShadowRules {

    private ShadowRules() {
    }

    /** 影の格。元の魔物の強さで決まり、強いほど抽出しにくく、呼んだときの上乗せが大きい */
    public enum Grade {
        GRUNT("grunt", 0.75, 1.00),
        VETERAN("veteran", 0.55, 1.15),
        CHAMPION("champion", 0.35, 1.30),
        SOVEREIGN("sovereign", 0.18, 1.50);

        private final String id;
        private final double baseChance;
        private final double power;

        Grade(String id, double baseChance, double power) {
            this.id = id;
            this.baseChance = baseChance;
            this.power = power;
        }

        public String id() {
            return id;
        }

        public double baseChance() {
            return baseChance;
        }

        /** 呼んだときの体力・攻撃力の倍率（レベルの上乗せとは別に掛ける） */
        public double power() {
            return power;
        }

        public String translationKey() {
            return "arcanelegacy.shadow.grade." + id;
        }

        public static Grade parse(String id) {
            for (Grade g : values()) {
                if (g.id.equals(id)) {
                    return g;
                }
            }
            return GRUNT;
        }
    }

    /** 元の魔物の最大体力とボスかどうかから格を決める */
    public static Grade grade(double maxHealth, boolean boss) {
        if (boss || maxHealth >= 250) {
            return Grade.SOVEREIGN;
        }
        if (maxHealth >= 80) {
            return Grade.CHAMPION;
        }
        if (maxHealth >= 30) {
            return Grade.VETERAN;
        }
        return Grade.GRUNT;
    }

    /**
     * 抽出が 1 回で成功する確率。格の基本値に、レベルが高いほど少し足し、自分のレベルに見合わない強さの魔物ほど引く。
     */
    public static double extractChance(double maxHealth, boolean boss, int playerLevel) {
        int level = Math.max(0, playerLevel);
        Grade grade = grade(maxHealth, boss);
        double comfortable = 20 + level * 6.0;
        double over = Math.max(0, maxHealth - comfortable) / (200 + level * 10.0);
        double chance = grade.baseChance() + Math.min(0.25, level * 0.005) - over;
        if (boss) {
            chance *= 0.7;
        }
        return Math.max(0.03, Math.min(0.95, chance));
    }

    /** 影の元の強さ: 抽出した魔物の 2/3（格・レベル・呪文の力はこの上に掛かる） */
    public static final double BASE_SCALE = 2.0 / 3.0;

    /** 呼び出した影の体力・攻撃力・防御の倍率（1.0 = 元の魔物と同じ。土台は {@link #BASE_SCALE}） */
    public static double power(Grade grade, int playerLevel) {
        return BASE_SCALE * grade.power() * (1 + Math.max(0, playerLevel) * ShadowConfig.get().powerPerLevel());
    }

    /** 合成の段階まで含めた倍率 */
    public static double power(Grade grade, int fuseLevel, int playerLevel) {
        return power(grade, playerLevel) * levelPower(fuseLevel);
    }

    // ------------------------------------------------------------------ 合成（ほかの影を食わせて強くする）

    /** 合成で上がる段階（+1〜+10）の上限 */
    public static final int MAX_LEVEL = 10;

    /** 段階 1 つあたりの体力・攻撃力・防御の上乗せ（+10 で 1.6 倍） */
    public static final double LEVEL_POWER = 0.06;

    /** 合成の段階の倍率 */
    public static double levelPower(int level) {
        return 1 + LEVEL_POWER * Math.max(0, Math.min(MAX_LEVEL, level));
    }

    /** level から次の段階に上がるのに要る経験 */
    public static int expToNext(int level) {
        return 4 + 3 * Math.max(0, level);
    }

    /** level まで上げるのに使った経験の合計 */
    public static int totalExp(int level, int exp) {
        int sum = Math.max(0, exp);
        for (int i = 0; i < level; i++) {
            sum += expToNext(i);
        }
        return sum;
    }

    /** 素材 1 体が与える経験: 格ごとの基本値（同じ種類なら 2 倍）＋素材がためていた経験の半分 */
    public static int fuseExp(Grade material, int materialLevel, int materialExp, boolean sameType) {
        int base = switch (material) {
            case GRUNT -> 2;
            case VETERAN -> 5;
            case CHAMPION -> 12;
            case SOVEREIGN -> 30;
        };
        return base * (sameType ? 2 : 1) + totalExp(materialLevel, materialExp) / 2;
    }

    /** 素材の元の能力（体力・攻撃力・防御）のうち、ベースの基礎能力に足される割合 */
    public static final double INHERIT = 0.25;

    /** 素材が前の合成でためていた基礎能力の上乗せのうち、引き継がれる割合 */
    public static final double INHERIT_BONUS = 0.5;

    /**
     * 素材 1 体が基礎能力に足す量。素材の元の値（魔物ごとに違う）の {@link #INHERIT} と、
     * 素材がためていた上乗せの {@link #INHERIT_BONUS}。同じ種類なら 1.5 倍
     */
    public static double inherit(double materialBase, double materialBonus, boolean sameType) {
        return (Math.max(0, materialBase) * INHERIT + Math.max(0, materialBonus) * INHERIT_BONUS) * (sameType ? 1.5 : 1.0);
    }

    /** 合成の結果。promoted は格が上がったか、gained は与えた経験 */
    public record Fusion(Grade grade, int level, int exp, boolean promoted, int gained) {
    }

    /**
     * 合成する。+10 の影に同じ種類の影を食わせると格が 1 つ上がり、段階は +0 に戻る（影王は上がらない）。
     * +10 の影に違う種類を食わせても経験はたまらない（能力と基礎能力は受け継ぐ）。
     */
    public static Fusion fuse(Grade grade, int level, int exp, Grade material, int materialLevel, int materialExp,
                              boolean sameType) {
        int gained = fuseExp(material, materialLevel, materialExp, sameType);
        if (level >= MAX_LEVEL) {
            if (sameType && grade != Grade.SOVEREIGN) {
                return new Fusion(Grade.values()[grade.ordinal() + 1], 0, 0, true, gained);
            }
            return new Fusion(grade, MAX_LEVEL, 0, false, 0);
        }
        int lv = level;
        int xp = exp + gained;
        while (lv < MAX_LEVEL && xp >= expToNext(lv)) {
            xp -= expToNext(lv);
            lv++;
        }
        if (lv >= MAX_LEVEL) {
            xp = 0;
        }
        return new Fusion(grade, lv, xp, false, gained);
    }

    /** 残り火の寿命（tick） */
    public static int remnantTicks() {
        return ShadowConfig.get().remnantSeconds() * 20;
    }

    /** 倒された影が再び呼べるまで（tick） */
    public static int reformTicks() {
        return ShadowConfig.get().reformSeconds() * 20;
    }
}
