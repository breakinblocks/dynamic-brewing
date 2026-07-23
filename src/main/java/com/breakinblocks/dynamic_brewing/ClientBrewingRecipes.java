package com.breakinblocks.dynamic_brewing;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Client-side copy of server brewing recipes, synchronized after datapack reloads. */
public final class ClientBrewingRecipes {
    private static volatile List<RecipeHolder<BrewingRecipe>> recipes = List.of();
    private static volatile long revision;

    private ClientBrewingRecipes() {}

    public static List<RecipeHolder<BrewingRecipe>> recipes() {
        return recipes;
    }

    public static long revision() {
        return revision;
    }

    public static void replace(List<RecipeHolder<BrewingRecipe>> recipes) {
        ClientBrewingRecipes.recipes = List.copyOf(recipes);
        revision++;
    }
}
