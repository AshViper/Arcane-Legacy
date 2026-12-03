package com.arcanelegacy.neoforge.menu;

import com.arcanelegacy.neoforge.item.SpellBookItem;
import com.arcanelegacy.neoforge.item.SpellScrollItem;
import com.arcanelegacy.neoforge.registry.ModItems;
import com.arcanelegacy.neoforge.registry.ModMenus;
import com.arcanelegacy.spell.Spell;
import com.arcanelegacy.spell.SpellBookData;
import com.arcanelegacy.spell.SpellBookLayout;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 魔導書スクリーン。上段のスペルマスに巻物を入れると、その並びが魔導書のスペル一覧になる。
 * マスの中身は変更のたびにサーバー側で魔導書の NBT へ書き戻す。
 */
public class SpellBookMenu extends AbstractContainerMenu {
    private static final int SPELL_SLOTS = SpellBookData.MAX_SPELLS;

    private final Player player;
    private final InteractionHand hand;
    private final SimpleContainer spellContainer = new SimpleContainer(SPELL_SLOTS);

    public SpellBookMenu(int id, Inventory inventory, InteractionHand hand) {
        super(ModMenus.SPELL_BOOK.get(), id);
        this.player = inventory.player;
        this.hand = hand;

        if (!player.level().isClientSide) {
            List<Spell> spells = SpellBookItem.getSpells(book());
            for (int i = 0; i < spells.size() && i < SPELL_SLOTS; i++) {
                spellContainer.setItem(i, SpellScrollItem.withRank(ModItems.scrollFor(spells.get(i)),
                        SpellBookItem.getRank(book(), spells.get(i))));
            }
            // 初期配置が終わってから監視を始める
            spellContainer.addListener(c -> save());
        }

        for (int i = 0; i < SPELL_SLOTS; i++) {
            addSlot(new SpellSlot(spellContainer, i, SpellBookLayout.spellX(i), SpellBookLayout.spellY(i)));
        }

        // 手に持っている魔導書のスロットは動かせないようにする（メインハンドのみ。オフハンドはメニューに出ない）
        int locked = hand == InteractionHand.MAIN_HAND ? inventory.selected : -1;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9,
                        SpellBookLayout.INVENTORY_X + col * 18, SpellBookLayout.INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            final boolean isBook = col == locked;
            addSlot(new Slot(inventory, col, SpellBookLayout.INVENTORY_X + col * 18, SpellBookLayout.HOTBAR_Y) {
                @Override
                public boolean mayPickup(Player p) {
                    return !isBook;
                }
            });
        }
    }

    private ItemStack book() {
        return player.getItemInHand(hand);
    }

    /** マスの並びを魔導書へ書き戻す（サーバー側）。選択中のスペルは、残っていれば維持する。 */
    private void save() {
        ItemStack book = book();
        if (!(book.getItem() instanceof SpellBookItem)) return;

        List<Spell> before = SpellBookItem.getSpells(book);
        int selectedIndex = SpellBookItem.getSelected(book);
        Spell selected = selectedIndex >= 0 && selectedIndex < before.size() ? before.get(selectedIndex) : null;

        List<Spell> after = new ArrayList<>();
        for (int i = 0; i < SPELL_SLOTS; i++) {
            if (spellContainer.getItem(i).getItem() instanceof SpellScrollItem scroll) {
                after.add(scroll.getSpell());
                SpellBookItem.setRank(book, scroll.getSpell(), SpellScrollItem.getRank(spellContainer.getItem(i)));
            }
        }
        SpellBookItem.setSpells(book, after);
        SpellBookItem.setSelected(book, Math.max(0, after.indexOf(selected)));
    }

    private boolean hasSpell(Spell spell) {
        for (int i = 0; i < SPELL_SLOTS; i++) {
            if (spellContainer.getItem(i).getItem() instanceof SpellScrollItem scroll && scroll.getSpell() == spell) return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < SPELL_SLOTS) {
            if (!moveItemStackTo(stack, SPELL_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!(stack.getItem() instanceof SpellScrollItem) || !moveItemStackTo(stack, 0, SPELL_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return book().getItem() instanceof SpellBookItem;
    }

    /** 巻物だけを受け付け、同じスペルは1つまで。 */
    private class SpellSlot extends Slot {
        SpellSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof SpellScrollItem scroll && !hasSpell(scroll.getSpell());
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
