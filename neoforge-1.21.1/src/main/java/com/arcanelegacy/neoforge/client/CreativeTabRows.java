package com.arcanelegacy.neoforge.client;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.item.SpellScrollItem;
import com.arcanelegacy.neoforge.registry.ModCreativeTabs;
import com.arcanelegacy.neoforge.registry.ModItems;
import com.arcanelegacy.spell.Element;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 専用タブを属性ごとに改行し、各属性の前に横一列ぶんの見出しを描く。見出しはアイテムではなく、
 * 画面に並んだ後で 1 行を空マスにして、その上に帯を重ねる。
 */
public final class CreativeTabRows {
    private static final int COLUMNS = 9;
    private static final int ROWS = 5;

    private CreativeTabRows() {}

    public static void onRender(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof CreativeModeInventoryScreen screen)) return;
        var shown = screen.getMenu().items;
        var tab = ModCreativeTabs.MAIN.get().getDisplayItems();
        // 専用タブが並べ直された直後（未整形）のときだけ処理する
        if (tab.isEmpty() || shown.size() != tab.size() || shown.get(0) != tab.iterator().next()) return;

        List<ItemStack> rows = new ArrayList<>();
        Element previous = null;
        for (ItemStack stack : shown) {
            if (stack.getItem() instanceof SpellScrollItem scroll && scroll.getSpell().element() != previous) {
                previous = scroll.getSpell().element();
                // 前の行を埋めてから、見出し用の空行を 1 行入れる
                while (rows.size() % COLUMNS != 0) rows.add(ItemStack.EMPTY);
                for (int i = 0; i < COLUMNS; i++) rows.add(ItemStack.EMPTY);
            }
            rows.add(stack);
        }
        if (rows.size() == shown.size()) return;
        shown.clear();
        shown.addAll(rows);
        screen.getMenu().scrollTo(0.0F);
    }

    /** 空行にした見出しの行へ帯の絵と名前を描く（座標は画面の左上が原点）。 */
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        if (!(event.getContainerScreen() instanceof CreativeModeInventoryScreen screen)) return;
        var items = screen.getMenu().items;
        var tab = ModCreativeTabs.MAIN.get().getDisplayItems();
        if (tab.isEmpty() || items.isEmpty() || items.get(0) != tab.iterator().next()) return;

        int top = topRow(screen, items);
        if (top < 0) return;
        GuiGraphics graphics = event.getGuiGraphics();
        for (int row = 0; row < ROWS; row++) {
            Element element = headerAt(items, top + row);
            if (element == null) continue;
            int y = 17 + row * 18;
            ResourceLocation banner = ResourceLocation.fromNamespaceAndPath(ArcaneLegacy.MOD_ID, element.headerPath());
            graphics.blit(banner, 8, y, 162, 18, 0, 0, 324, 36, 324, 36);
            graphics.drawString(Minecraft.getInstance().font, Component.translatable(element.headerKey()), 30, y + 5, 0xFFFFFF, true);
        }
    }

    /** 一番上に見えている行。マスの中身は一覧と同じインスタンスなので、そこから逆算する。 */
    private static int topRow(CreativeModeInventoryScreen screen, List<ItemStack> items) {
        for (int slot = 0; slot < ROWS * COLUMNS; slot++) {
            ItemStack stack = screen.getMenu().slots.get(slot).getItem();
            if (stack.isEmpty()) continue;
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i) == stack) return (i - slot) / COLUMNS;
            }
            return -1;
        }
        return -1;
    }

    /** その行が見出し（空行で、次の行が巻物で始まる）なら属性、違えば null。 */
    private static Element headerAt(List<ItemStack> items, int row) {
        int next = (row + 1) * COLUMNS;
        if (next >= items.size()) return null;
        for (int i = row * COLUMNS; i < next; i++) {
            if (!items.get(i).isEmpty()) return null;
        }
        return items.get(next).getItem() instanceof SpellScrollItem scroll ? scroll.getSpell().element() : null;
    }
}
