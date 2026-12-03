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

    // ---- 時間
    /** 周囲の時間を止める（専用の処理、数値は TimeRules） */
    public static final Spell TIME_STOP = register(new Spell(ArcaneLegacy.MOD_ID + ":time_stop", "time_stop", Element.TIME, 70, 600, 0xFF6EC0, 40));
    /** 数秒前の位置と体力に戻る（専用の処理、数値は TimeRules） */
    public static final Spell TIME_REWIND = register(new Spell(ArcaneLegacy.MOD_ID + ":time_rewind", "time_rewind", Element.TIME, 45, 400, 0xFF90D0, 20));
    /** 自分の時間を早める */
    public static final Spell CLOCK_UP = art("clock_up", Element.TIME, 35, 400, 0xFFA8E0, 15,
            ArtSpell.of(ArtSpell.Shape.SELF).status(ArtSpell.Effect.SPEED, 300, 2).status(ArtSpell.Effect.HASTE, 300, 2).build());
    /** 時の流れが淀む陣を張る */
    public static final Spell STASIS_FIELD = art("stasis_field", Element.TIME, 40, 240, 0xC050A0, 25,
            ArtSpell.of(ArtSpell.Shape.ZONE_AIM).range(24).radius(5).damage(1).duration(160).status(ArtSpell.Effect.SLOW, 30, 4).build());
    /** 相手の時間を一気に進めて朽ちさせる */
    public static final Spell TIME_DECAY = art("time_decay", Element.TIME, 35, 120, 0xD04890, 25,
            ArtSpell.of(ArtSpell.Shape.STRIKE).range(24).radius(1.5).damage(10).status(ArtSpell.Effect.WEAKNESS, 200, 1).status(ArtSpell.Effect.SLOW, 200, 1).build());

    // ---- 重力
    /** 狙った地点を重圧で押し潰し、空中の相手は叩き落とす */
    public static final Spell GRAVITY_PRESS = art("gravity_press", Element.GRAVITY, 30, 60, 0x5A6CFF, 20,
            ArtSpell.of(ArtSpell.Shape.STRIKE).range(24).radius(3).damage(8).lift(-1.2).status(ArtSpell.Effect.SLOW, 80, 3).build());
    /** 重力を反転させて打ち上げ、落下させる */
    public static final Spell GRAVITY_FLIP = art("gravity_flip", Element.GRAVITY, 30, 100, 0x7A90FF, 20,
            ArtSpell.of(ArtSpell.Shape.STRIKE).range(24).radius(4).damage(2).lift(1.2).build());
    /** 引力で敵を渦に巻き込み、潮汐力で引き裂き、最後に蒸発してはじける */
    public static final Spell BLACK_HOLE = art("black_hole", Element.GRAVITY, 55, 300, 0x2A30A0, 35,
            ArtSpell.of(ArtSpell.Shape.BLACK_HOLE).range(28).radius(8).damage(3).duration(140).build());
    /** 前方の相手を斥力ではね飛ばす */
    public static final Spell REPULSION = art("repulsion", Element.GRAVITY, 25, 60, 0x90E0FF, 10,
            ArtSpell.of(ArtSpell.Shape.CONE).range(7).damage(4).push(1.8).lift(0.35).build());
    /** 自分の重さを軽くする */
    public static final Spell WEIGHTLESS = art("weightless", Element.GRAVITY, 25, 300, 0xB0C8FF, 15,
            ArtSpell.of(ArtSpell.Shape.SELF).status(ArtSpell.Effect.JUMP, 400, 3).status(ArtSpell.Effect.SLOW_FALLING, 400, 0).status(ArtSpell.Effect.SPEED, 400, 0).build());

    // ---- 展開型の領域（属性ごとに1つ）
    /** 焦熱領域 */
    public static final Spell INFERNO_DOMAIN = art("inferno_domain", Element.FIRE, 70, 900, 0xFF5010, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(3).burn(3).ally(ArtSpell.Effect.RESISTANCE, 0).build());
    /** 蒼海領域 */
    public static final Spell TIDAL_DOMAIN = art("tidal_domain", Element.WATER, 70, 900, 0x2A90FF, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(1).heal(1).push(0.35).status(ArtSpell.Effect.SLOW, 30, 1).ally(ArtSpell.Effect.REGEN, 0).build());
    /** 雷霆領域 */
    public static final Spell STORM_DOMAIN = art("storm_domain", Element.LIGHTNING, 70, 900, 0xFFE830, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(3).ally(ArtSpell.Effect.SPEED, 1).ally(ArtSpell.Effect.HASTE, 1).build());
    /** 樹海領域 */
    public static final Spell FOREST_DOMAIN = art("forest_domain", Element.NATURE, 70, 900, 0x3AC030, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(1).status(ArtSpell.Effect.SLOW, 30, 4).status(ArtSpell.Effect.POISON, 50, 1).ally(ArtSpell.Effect.REGEN, 1).build());
    /** 聖光領域 */
    public static final Spell HOLY_DOMAIN = art("holy_domain", Element.LIGHT, 70, 900, 0xFFF3B0, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(3).heal(1).ally(ArtSpell.Effect.RESISTANCE, 1).build());
    /** 常闇領域 */
    public static final Spell SHADOW_DOMAIN = art("shadow_domain", Element.DARK, 70, 900, 0x6A18C0, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(2).status(ArtSpell.Effect.BLINDNESS, 40, 0).status(ArtSpell.Effect.WEAKNESS, 40, 1).status(ArtSpell.Effect.WITHER, 40, 0).build());
    /** 爆裂領域 */
    public static final Spell DETONATION_DOMAIN = art("detonation_domain", Element.EXPLOSION, 70, 900, 0xFF8010, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(6).push(0.4).lift(0.3).ally(ArtSpell.Effect.RESISTANCE, 0).build());
    /** 颶風領域 */
    public static final Spell TEMPEST_DOMAIN = art("tempest_domain", Element.WIND, 70, 900, 0x80E8C8, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(2).push(-0.3).lift(0.25).ally(ArtSpell.Effect.SPEED, 1).ally(ArtSpell.Effect.JUMP, 1).ally(ArtSpell.Effect.SLOW_FALLING, 0).build());
    /** 刻界領域 */
    public static final Spell CHRONO_DOMAIN = art("chrono_domain", Element.TIME, 70, 900, 0xFF70C0, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(1).status(ArtSpell.Effect.SLOW, 30, 2).ally(ArtSpell.Effect.SPEED, 2).ally(ArtSpell.Effect.HASTE, 2).build());

    /** 超重領域 */
    public static final Spell GRAVITY_DOMAIN = art("gravity_domain", Element.GRAVITY, 70, 900, 0x5060E0, 50,
            ArtSpell.of(ArtSpell.Shape.FIELD).radius(9).duration(200).damage(2).push(-0.15).lift(-0.8).status(ArtSpell.Effect.SLOW, 30, 3).ally(ArtSpell.Effect.JUMP, 2).ally(ArtSpell.Effect.SLOW_FALLING, 0).build());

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
