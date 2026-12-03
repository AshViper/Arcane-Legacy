package com.arcanelegacy.spell;

/** スペルの属性（MC 非依存）。 */
public enum Element {
    FIRE("fire"),
    WATER("water"),
    LIGHTNING("lightning"),
    NATURE("nature"),
    LIGHT("light"),
    DARK("dark"),
    EXPLOSION("explosion"),
    WIND("wind"),
    TIME("time"),
    GRAVITY("gravity");

    private final String name;

    Element(String name) {
        this.name = name;
    }

    /** 専用タブの見出しの翻訳キー。 */
    public String headerKey() {
        return "creative.arcanelegacy.header." + name;
    }

    /** 見出しの帯の絵（assets/arcanelegacy/ 以下のパス、324×36）。 */
    public String headerPath() {
        return "textures/gui/header/" + name + ".png";
    }

    public String translationKey() {
        return "element.arcanelegacy." + name;
    }
}
