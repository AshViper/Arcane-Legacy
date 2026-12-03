package com.arcanelegacy.neoforge.recipe;

import com.arcanelegacy.neoforge.item.SpellScrollItem;
import com.arcanelegacy.neoforge.registry.ModRecipes;
import com.arcanelegacy.spell.SpellRank;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** 巻物の強化：巻物1枚と、次のランクの素材を必要な数だけ並べる（形は自由）。素材と数は {@link SpellRank}。 */
public class ScrollUpgradeRecipe extends CustomRecipe {
    public ScrollUpgradeRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput inv, Level level) {
        return !upgrade(inv).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput inv, HolderLookup.Provider registries) {
        return upgrade(inv);
    }

    /** 作れる組み合わせなら強化後の巻物、違えば空 */
    private static ItemStack upgrade(CraftingInput inv) {
        ItemStack scroll = ItemStack.EMPTY;
        List<ItemStack> others = new ArrayList<>();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (!(stack.getItem() instanceof SpellScrollItem)) others.add(stack);
            else if (scroll.isEmpty()) scroll = stack;
            else return ItemStack.EMPTY;
        }
        if (scroll.isEmpty()) return ItemStack.EMPTY;
        SpellRank next = SpellScrollItem.getRank(scroll).next();
        if (next == null || others.size() != next.materialCount()) return ItemStack.EMPTY;
        for (ItemStack stack : others) {
            if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(next.material())) return ItemStack.EMPTY;
        }
        return SpellScrollItem.withRank(scroll.copyWithCount(1), next);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SCROLL_UPGRADE.get();
    }
}
