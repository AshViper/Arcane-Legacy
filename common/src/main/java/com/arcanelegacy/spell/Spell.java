package com.arcanelegacy.spell;

/**
 * スペルの定義（MC 非依存）。発動処理そのものは各ローダーの SpellCaster が id で振り分ける。
 *
 * @param id            "arcanelegacy:fireball" のような ID（本に記録される値）
 * @param name          翻訳キーの末尾（spell.arcanelegacy.&lt;name&gt;）
 * @param element       属性
 * @param manaCost      消費魔力
 * @param cooldownTicks 発動後のクールダウン（tick）
 * @param color         魔法陣の色（0xRRGGBB）
 * @param castTicks     詠唱時間（tick）。唱え終わった時点で魔法を放つ
 */
public record Spell(String id, String name, Element element, int manaCost, int cooldownTicks, int color, int castTicks) {
    public String translationKey() {
        return "spell.arcanelegacy." + name;
    }

    /** HUD 用アイコン（assets/arcanelegacy/ 以下のパス、16×16） */
    public String iconPath() {
        return "textures/gui/spell/" + name + ".png";
    }
}
