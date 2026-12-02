package com.arcanelegacy.spell;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔導書に書き込まれたスペル一覧の操作（MC 非依存）。
 * ローダー側は「;」区切りの文字列 SPELLS_KEY と選択中の番号 SELECTED_KEY をアイテムの NBT に保存する。
 */
public final class SpellBookData {
    public static final String SPELLS_KEY = "Spells";
    public static final String SELECTED_KEY = "Selected";
    public static final int MAX_SPELLS = 8;

    private SpellBookData() {}

    public static List<Spell> parse(String encoded) {
        List<Spell> list = new ArrayList<>();
        if (encoded == null || encoded.isEmpty()) return list;
        for (String id : encoded.split(";")) {
            Spell spell = Spells.get(id);
            if (spell != null) list.add(spell);
        }
        return list;
    }

    public static String encode(List<Spell> spells) {
        StringBuilder sb = new StringBuilder();
        for (Spell s : spells) {
            if (sb.length() > 0) sb.append(';');
            sb.append(s.id());
        }
        return sb.toString();
    }

    public enum InscribeResult { OK, ALREADY_KNOWN, FULL }

    public static InscribeResult canInscribe(List<Spell> spells, Spell spell) {
        if (spells.contains(spell)) return InscribeResult.ALREADY_KNOWN;
        if (spells.size() >= MAX_SPELLS) return InscribeResult.FULL;
        return InscribeResult.OK;
    }

    /** 選択番号を範囲内に丸める。スペルが無ければ -1。 */
    public static int clampSelected(List<Spell> spells, int selected) {
        if (spells.isEmpty()) return -1;
        return Math.floorMod(selected, spells.size());
    }
}
