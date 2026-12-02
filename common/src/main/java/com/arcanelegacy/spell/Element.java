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

    public String translationKey() {
        return "element.arcanelegacy." + name;
    }
}
