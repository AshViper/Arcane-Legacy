package com.arcanelegacy.neoforge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.neoforge.recipe.ScrollUpgradeRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ArcaneLegacy.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ScrollUpgradeRecipe>> SCROLL_UPGRADE =
            SERIALIZERS.register("scroll_upgrade", () -> new SimpleCraftingRecipeSerializer<>(ScrollUpgradeRecipe::new));

    private ModRecipes() {}
}
