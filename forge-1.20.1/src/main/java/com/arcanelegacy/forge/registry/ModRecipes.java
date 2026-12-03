package com.arcanelegacy.forge.registry;

import com.arcanelegacy.ArcaneLegacy;
import com.arcanelegacy.forge.recipe.ScrollUpgradeRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ArcaneLegacy.MOD_ID);

    public static final RegistryObject<RecipeSerializer<ScrollUpgradeRecipe>> SCROLL_UPGRADE =
            SERIALIZERS.register("scroll_upgrade", () -> new SimpleCraftingRecipeSerializer<>(ScrollUpgradeRecipe::new));

    private ModRecipes() {}
}
