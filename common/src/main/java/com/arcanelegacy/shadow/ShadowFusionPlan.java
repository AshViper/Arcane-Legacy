package com.arcanelegacy.shadow;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 合成の計算（Minecraft を参照しない）。サーバーの合成と、合成の画面の見込みの両方がこれを使う。
 *
 * <p>素材 1 体ごとに、ベースは経験（{@link ShadowRules#fuse}）、素材の魔物らしい能力 1 つと素材が受け継いでいた能力
 * （{@link ShadowTraits}）、素材の元の体力・攻撃力・防御の一部（{@link ShadowRules#inherit}）を得る。
 */
public final class ShadowFusionPlan {

    private ShadowFusionPlan() {
    }

    /**
     * 軍団の 1 体と、素材にしたときの中身。signature は素材として渡す能力の id、base* は元の魔物の能力値。
     * active は呼び出し中か（画面の表示だけに使う）
     */
    public record Shadow(int id, String type, ShadowRules.Grade grade, int level, int exp, Map<String, Integer> traits,
                         double bonusHealth, double bonusDamage, double bonusArmor,
                         String signature, double baseHealth, double baseDamage, double baseArmor, boolean active) {
    }

    /** 合成の結果。gained は与えた経験、promoted は格が上がった回数 */
    public record Outcome(ShadowRules.Grade grade, int level, int exp, Map<String, Integer> traits,
                          double health, double damage, double armor, int gained, int promoted) {
    }

    public static Outcome simulate(Shadow base, List<Shadow> materials) {
        ShadowRules.Grade grade = base.grade();
        int level = base.level();
        int exp = base.exp();
        Map<String, Integer> traits = new LinkedHashMap<>(base.traits());
        double health = base.bonusHealth();
        double damage = base.bonusDamage();
        double armor = base.bonusArmor();
        int gained = 0;
        int promoted = 0;
        for (Shadow m : materials) {
            if (m.id() == base.id()) {
                continue;
            }
            boolean same = m.type().equals(base.type());
            ShadowRules.Fusion f = ShadowRules.fuse(grade, level, exp, m.grade(), m.level(), m.exp(), same);
            grade = f.grade();
            level = f.level();
            exp = f.exp();
            gained += f.gained();
            if (f.promoted()) {
                promoted++;
            }
            ShadowTraits.add(traits, m.signature(), 1);
            ShadowTraits.merge(traits, m.traits());
            health += ShadowRules.inherit(m.baseHealth(), m.bonusHealth(), same);
            damage += ShadowRules.inherit(m.baseDamage(), m.bonusDamage(), same);
            armor += ShadowRules.inherit(m.baseArmor(), m.bonusArmor(), same);
        }
        return new Outcome(grade, level, exp, traits, health, damage, armor, gained, promoted);
    }
}
