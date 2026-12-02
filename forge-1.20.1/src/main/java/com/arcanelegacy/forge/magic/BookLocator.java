package com.arcanelegacy.forge.magic;

import com.arcanelegacy.forge.item.SpellBookItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/** 使う魔導書を探す。Curios の魔導書枠 → メインハンド → オフハンドの順。 */
public final class BookLocator {
    private BookLocator() {}

    public static ItemStack find(Player player) {
        ItemStack equipped = CuriosApi.getCuriosInventory(player).resolve()
                .flatMap(handler -> handler.findFirstCurio(stack -> stack.getItem() instanceof SpellBookItem))
                .map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
        if (!equipped.isEmpty()) return equipped;
        if (player.getMainHandItem().getItem() instanceof SpellBookItem) return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof SpellBookItem) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }
}
