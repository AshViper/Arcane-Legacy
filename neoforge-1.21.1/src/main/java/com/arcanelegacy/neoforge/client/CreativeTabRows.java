package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.neoforge.item.SpellScrollItem;
import com.arcanelegacy.neoforge.registry.ModCreativeTabs;
import com.arcanelegacy.neoforge.registry.ModItems;
import com.arcanelegacy.spell.Element;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 専用タブを属性ごとに改行して並べる。タブの中身には空スタックを登録できないため、
 * 画面に並んだ後で行末を空マスで埋める。
 */
public final class CreativeTabRows {
    private static final int COLUMNS = 9;

    private CreativeTabRows() {}

    private static Element headerOf(ItemStack stack) {
        for (var entry : ModItems.HEADERS.entrySet()) {
            if (stack.is(entry.getValue().get())) return entry.getKey();
        }
        return null;
    }

    public static void onRender(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen screen)) return;
        var shown = screen.getMenu().items;
        var tab = ModCreativeTabs.MAIN.get().getDisplayItems();
        // 専用タブが並べ直された直後（未整形）のときだけ処理する
        if (tab.isEmpty() || shown.size() != tab.size() || shown.get(0) != tab.iterator().next()) return;

        List<ItemStack> rows = new ArrayList<>();
        Element previous = null;
        for (ItemStack stack : shown) {
            // 見出しが行頭。巻物は直前の見出しと同じ行に続く
            Element element = stack.getItem() instanceof SpellScrollItem scroll ? scroll.getSpell().element() : headerOf(stack);
            if (element != previous) {
                while (rows.size() % COLUMNS != 0) rows.add(ItemStack.EMPTY);
            }
            previous = element;
            rows.add(stack);
        }
        if (rows.size() == shown.size()) return;
        shown.clear();
        shown.addAll(rows);
        screen.getMenu().scrollTo(0.0F);
    }
}
