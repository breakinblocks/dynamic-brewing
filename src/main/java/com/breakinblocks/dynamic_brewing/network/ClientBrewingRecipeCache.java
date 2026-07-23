package com.breakinblocks.dynamic_brewing.network;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class ClientBrewingRecipeCache {
    private static volatile List<RecipeHolder<BrewingRecipe>> recipes = List.of();
    private static Runnable reloadListener = () -> {};

    private ClientBrewingRecipeCache() {}

    public static List<RecipeHolder<BrewingRecipe>> recipes() {
        return recipes;
    }

    public static void setReloadListener(Runnable listener) {
        reloadListener = listener;
    }

    static void replace(List<RecipeHolder<BrewingRecipe>> recipes) {
        ClientBrewingRecipeCache.recipes = List.copyOf(recipes);
        reloadListener.run();
    }
}
