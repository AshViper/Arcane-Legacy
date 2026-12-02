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
    WIND("wind");

    private final String name;

    Element(String name) {
        this.name = name;
    }

    /** 専用タブの見出しアイテムの ID。 */
    public String headerId() {
        return name + "_header";
    }

    public String translationKey() {
        return "element.arcanelegacy." + name;
    }
}
