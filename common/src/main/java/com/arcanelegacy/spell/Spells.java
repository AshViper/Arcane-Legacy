package com.arcanelegacy.spell;

import com.arcanelegacy.ArcaneLegacy;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** スペル一覧。新しいスペルはここに追加し、各ローダーの SpellCaster に発動処理を書く。 */
public final class Spells {
    private static final Map<String, Spell> BY_ID = new LinkedHashMap<>();
    private static final Map<String, ArtSpell> ART = new LinkedHashMap<>();

    public static final Spell FIREBALL = register(new Spell(ArcaneLegacy.MOD_ID + ":fireball", "fireball", Element.FIRE, 20, 10, 0xFF7A1E, 20));
    /** 自己強化：火炎耐性・攻撃力上昇・移動速度上昇（効果時間は ProminenceRules） */
    public static final Spell PROMINENCE = register(new Spell(ArcaneLegacy.MOD_ID + ":prominence", "prominence", Element.FIRE, 40, 100, 0xFF4A10, 30));

    /** 視線先の mob の足元に火柱：ダメージ・燃焼・鈍足（数値は BurningRules） */
    public static final Spell BURNING = register(new Spell(ArcaneLegacy.MOD_ID + ":burning", "burning", Element.FIRE, 30, 60, 0xFF3A0A, 30));

    /** 水弾：ダメージ・ノックバック・消火。火に強い相手には倍のダメージ（数値は AquaBoltRules） */
    public static final Spell AQUA_BOLT = register(new Spell(ArcaneLegacy.MOD_ID + ":aqua_bolt", "aqua_bolt", Element.WATER, 20, 10, 0x3AA0FF, 20));
    /** 自己強化：水中呼吸・再生・泳ぐ速さ上昇・燃えない（効果時間は AquaVeilRules） */
    public static final Spell AQUA_VEIL = register(new Spell(ArcaneLegacy.MOD_ID + ":aqua_veil", "aqua_veil", Element.WATER, 40, 100, 0x2A70FF, 30));
    /** 視線先の mob の足元に間欠泉：ダメージ・打ち上げ・鈍足（数値は GeyserRules） */
    public static final Spell GEYSER = register(new Spell(ArcaneLegacy.MOD_ID + ":geyser", "geyser", Element.WATER, 30, 60, 0x1E8CE0, 30));

    /** 視線先の mob に落雷：ダメージ・鈍足（数値は ElementSpellRules） */
    public static final Spell THUNDERBOLT = register(new Spell(ArcaneLegacy.MOD_ID + ":thunderbolt", "thunderbolt", Element.LIGHTNING, 30, 60, 0xFFE94A, 30));
    /** 自己回復：即時回復＋再生（数値は ElementSpellRules） */
    public static final Spell REGROWTH = register(new Spell(ArcaneLegacy.MOD_ID + ":regrowth", "regrowth", Element.NATURE, 35, 200, 0x4ADB3A, 30));
    /** 周囲を照らす：発光付与、アンデッドに大ダメージ（数値は ElementSpellRules） */
    public static final Spell RADIANCE = register(new Spell(ArcaneLegacy.MOD_ID + ":radiance", "radiance", Element.LIGHT, 35, 100, 0xFFF3B0, 30));
    /** 視線の直線上を貫く光の槍（数値は LightRules） */
    public static final Spell HOLY_LANCE = register(new Spell(ArcaneLegacy.MOD_ID + ":holy_lance", "holy_lance", Element.LIGHT, 20, 20, 0xFFF3B0, 20));
    /** 狙った地点に光の柱を落とす大技（数値は LightRules） */
    public static final Spell JUDGMENT = register(new Spell(ArcaneLegacy.MOD_ID + ":judgment", "judgment", Element.LIGHT, 60, 300, 0xFFE680, 50));
    /** 足元に回復の陣を残す（数値は LightRules） */
    public static final Spell SANCTUARY = register(new Spell(ArcaneLegacy.MOD_ID + ":sanctuary", "sanctuary", Element.LIGHT, 45, 400, 0xFFF9D0, 30));
    /** 自己強化：衝撃吸収の障壁（数値は LightRules） */
    public static final Spell LIGHT_SHIELD = register(new Spell(ArcaneLegacy.MOD_ID + ":light_shield", "light_shield", Element.LIGHT, 30, 300, 0xFFFFE0, 20));
    /** 視線先の mob を影で縛る：ダメージ・衰弱(ウィザー)・盲目・鈍足（数値は ElementSpellRules） */
    public static final Spell SHADOW_BIND = register(new Spell(ArcaneLegacy.MOD_ID + ":shadow_bind", "shadow_bind", Element.DARK, 30, 80, 0x8A2BE2, 30));

    /** 視線先の mob の足元で爆発：範囲ダメージ・吹き飛ばし。地形は壊さない（数値は BlastRules） */
    public static final Spell BLAST = register(new Spell(ArcaneLegacy.MOD_ID + ":blast", "blast", Element.EXPLOSION, 35, 80, 0xFFB030, 40));

    /** 視線先のブロック・相手の位置で核爆発：超広範囲のダメージ・吹き飛ばし・クレーター（数値は ExplosionRules） */
    public static final Spell EXPLOSION = register(new Spell(ArcaneLegacy.MOD_ID + ":explosion", "explosion", Element.EXPLOSION, 80, 600, 0xFF6A1A, 80));

    /** 視線先に突風：範囲ダメージ・強い吹き飛ばし・打ち上げ（数値は WindRules） */
    public static final Spell GALE = register(new Spell(ArcaneLegacy.MOD_ID + ":gale", "gale", Element.WIND, 25, 50, 0x9FEFD8, 24));
    /** 自己強化：移動速度上昇・跳躍力上昇・落下速度低下（数値は WindRules） */
    public static final Spell TAILWIND = register(new Spell(ArcaneLegacy.MOD_ID + ":tailwind", "tailwind", Element.WIND, 35, 200, 0x7FDCC8, 24));

    // ---- 汎用の発動処理で動くスペル（中身は art()）
    /** 前方に炎の波を放つ */
    public static final Spell FLAME_WAVE = art("flame_wave", Element.FIRE, 30, 60, 0xFF6A14, 20,
            ArtSpell.of(ArtSpell.Shape.CONE).range(8).damage(7).burn(5).build());
    /** 狙った地点に隕石を落とす */
    public static final Spell METEOR = art("meteor", Element.FIRE, 60, 300, 0xFF3200, 50,
            ArtSpell.of(ArtSpell.Shape.STRIKE).range(32).radius(5).damage(18).burn(8).push(0.8).lift(0.4).build());
    /** 足元に癒しの雨を降らせる */
    public static final Spell HEALING_RAIN = art("healing_rain", Element.WATER, 45, 300, 0x6AC8FF, 30,
            ArtSpell.of(ArtSpell.Shape.ZONE_SELF).radius(5).heal(1).duration(160).build());
    /** 悪い効果と炎を洗い流して回復 */
    public static final Spell PURIFY = art("purify", Element.WATER, 30, 200, 0x9AE0FF, 20,
            ArtSpell.of(ArtSpell.Shape.SELF).heal(6).build());
    /** 敵から敵へ連鎖する雷 */
    public static final Spell CHAIN_LIGHTNING = art("chain_lightning", Element.LIGHTNING, 30, 60, 0xFFEE60, 12,
            ArtSpell.of(ArtSpell.Shape.CHAIN).range(20).radius(6).damage(7).count(5).build());
    /** 雷になって突き抜ける */
    public static final Spell LIGHTNING_STEP = art("lightning_step", Element.LIGHTNING, 20, 40, 0xFFF080, 5,
            ArtSpell.of(ArtSpell.Shape.DASH).range(10).radius(1.5).damage(6).build());
    /** 狙った地点に雷雨を呼ぶ */
    public static final Spell THUNDER_STORM = art("thunder_storm", Element.LIGHTNING, 55, 300, 0xE8D020, 30,
            ArtSpell.of(ArtSpell.Shape.ZONE_AIM).range(28).radius(5).damage(4).duration(100).build());
    /** 帯電して移動と掘る・振る速さを上げる */
    public static final Spell OVERCHARGE = art("overcharge", Element.LIGHTNING, 30, 300, 0xFFFFA0, 10,
            ArtSpell.of(ArtSpell.Shape.SELF).status(ArtSpell.Effect.SPEED, 400, 2).status(ArtSpell.Effect.HASTE, 400, 2).build());
    /** 根で相手を縛る */
    public static final Spell ROOT_BIND = art("root_bind", Element.NATURE, 25, 80, 0x3A9A2A, 20,
            ArtSpell.of(ArtSpell.Shape.STRIKE).range(24).radius(1.5).damage(3).status(ArtSpell.Effect.SLOW, 100, 6).status(ArtSpell.Effect.WEAKNESS, 100, 0).build());
    /** 茨の茂みを生やす */
    public static final Spell THORN_FIELD = art("thorn_field", Element.NATURE, 35, 160, 0x2F8F30, 25,
            ArtSpell.of(ArtSpell.Shape.ZONE_AIM).range(24).radius(4).damage(2).duration(160).status(ArtSpell.Effect.SLOW, 30, 2).build());
    /** 毒の胞子をまき散らす */
    public static final Spell POISON_SPORE = art("poison_spore", Element.NATURE, 30, 120, 0x8AC030, 20,
            ArtSpell.of(ArtSpell.Shape.STRIKE).range(24).radius(4).damage(1).status(ArtSpell.Effect.POISON, 160, 1).build());
    /** 樹皮をまとって身を守る */
    public static final Spell BARK_SKIN = art("bark_skin", Element.NATURE, 30, 400, 0x6A8A2A, 20,
            ArtSpell.of(ArtSpell.Shape.SELF).status(ArtSpell.Effect.RESISTANCE, 400, 1).status(ArtSpell.Effect.REGEN, 100, 0).build());
    /** 影の狼を2匹呼ぶ */
    public static final Spell SHADOW_WOLVES = art("shadow_wolves", Element.DARK, 35, 200, 0x6A20C0, 30,
            ArtSpell.of(ArtSpell.Shape.SUMMON).summon(ArtSpell.Summon.WOLF, 2, 900).build());
    /** 影の骸骨兵を2体呼ぶ */
    public static final Spell BONE_SOLDIER = art("bone_soldier", Element.DARK, 40, 240, 0x7030A0, 30,
            ArtSpell.of(ArtSpell.Shape.SUMMON).summon(ArtSpell.Summon.SKELETON, 2, 900).build());
    /** 影の亡霊を3体呼ぶ */
    public static final Spell WRAITH_SWARM = art("wraith_swarm", Element.DARK, 45, 300, 0x9040E0, 35,
            ArtSpell.of(ArtSpell.Shape.SUMMON).summon(ArtSpell.Summon.VEX, 3, 500).build());
    /** 影の巨兵を呼ぶ */
    public static final Spell SHADOW_COLOSSUS = art("shadow_colossus", Element.DARK, 80, 900, 0x40106A, 60,
            ArtSpell.of(ArtSpell.Shape.SUMMON).summon(ArtSpell.Summon.GOLEM, 1, 900).build());
    /** 小さな爆発をすばやく起こす */
    public static final Spell SPARK_BOMB = art("spark_bomb", Element.EXPLOSION, 15, 20, 0xFFC040, 8,
            ArtSpell.of(ArtSpell.Shape.STRIKE).radius(2.5).damage(6).push(0.5).lift(0.25).build());
    /** 敵が踏むと爆発する仕掛け */
    public static final Spell BLAST_MINE = art("blast_mine", Element.EXPLOSION, 30, 100, 0xFF9020, 20,
            ArtSpell.of(ArtSpell.Shape.MINE).range(20).radius(4).damage(14).duration(600).push(1.0).lift(0.6).build());
    /** 狙った地点のまわりで連続爆発 */
    public static final Spell CLUSTER_BLAST = art("cluster_blast", Element.EXPLOSION, 55, 240, 0xFF7810, 40,
            ArtSpell.of(ArtSpell.Shape.CLUSTER).range(28).damage(7).count(6).push(0.4).lift(0.3).build());
    /** 風に乗って前へ飛ぶ */
    public static final Spell AIR_DASH = art("air_dash", Element.WIND, 15, 40, 0xC0FFF0, 3,
            ArtSpell.of(ArtSpell.Shape.DASH).range(9).radius(1.5).damage(2).push(0.8).build());
    /** 直線上を切り裂く風の刃 */
    public static final Spell WIND_BLADE = art("wind_blade", Element.WIND, 20, 30, 0xB0F0D8, 10,
            ArtSpell.of(ArtSpell.Shape.LINE).range(20).radius(1.0).damage(7).push(0.3).build());
    /** 敵を吸い寄せて巻き上げる竜巻 */
    public static final Spell TORNADO = art("tornado", Element.WIND, 50, 240, 0x80D8C0, 30,
            ArtSpell.of(ArtSpell.Shape.ZONE_AIM).radius(5).damage(2).duration(100).push(-0.25).lift(0.45).build());

    private Spells() {}

    private static Spell register(Spell spell) {
        BY_ID.put(spell.id(), spell);
        return spell;
    }

    private static Spell art(String name, Element element, int mana, int cooldown, int color, int cast, ArtSpell art) {
        Spell spell = register(new Spell(ArcaneLegacy.MOD_ID + ":" + name, name, element, mana, cooldown, color, cast));
        ART.put(spell.id(), art);
        return spell;
    }

    /** 汎用の発動処理で動くスペルならその中身、専用の処理があるスペルは null */
    public static ArtSpell art(Spell spell) {
        return ART.get(spell.id());
    }

    public static Spell get(String id) {
        return BY_ID.get(id);
    }

    public static Collection<Spell> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
