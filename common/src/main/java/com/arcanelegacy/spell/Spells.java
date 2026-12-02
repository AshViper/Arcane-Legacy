package com.arcanelegacy.spell;

import com.arcanelegacy.ArcaneLegacy;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** スペル一覧。新しいスペルはここに追加し、各ローダーの SpellCaster に発動処理を書く。 */
public final class Spells {
    private static final Map<String, Spell> BY_ID = new LinkedHashMap<>();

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

    private Spells() {}

    private static Spell register(Spell spell) {
        BY_ID.put(spell.id(), spell);
        return spell;
    }

    public static Spell get(String id) {
        return BY_ID.get(id);
    }

    public static Collection<Spell> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
