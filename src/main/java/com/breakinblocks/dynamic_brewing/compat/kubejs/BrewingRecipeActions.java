package com.breakinblocks.dynamic_brewing.compat.kubejs;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import dev.latvian.mods.kubejs.recipe.KubeRecipe;
import dev.latvian.mods.kubejs.recipe.RecipesKubeEvent;
import dev.latvian.mods.kubejs.recipe.filter.RecipeFilter;
import dev.latvian.mods.kubejs.recipe.filter.TypeFilter;
import dev.latvian.mods.rhino.Context;

public final class BrewingRecipeActions {
    private static final RecipeFilter BREWING_TYPE_FILTER = new TypeFilter(BrewingRecipe.ID);

    private final RecipesKubeEvent event;

    public BrewingRecipeActions(RecipesKubeEvent event) {
        this.event = event;
    }

    /** Adds a brewing recipe: output, bottle/container input, then catalyst ingredient. */
    public KubeRecipe add(Context cx, Object output, Object input, Object ingredient) {
        var function = event.getRecipeFunction(BrewingRecipe.ID.toString());
        if (function == null) {
            throw Context.reportRuntimeError("Dynamic Brewing recipe schema is unavailable", cx);
        }

        return function.call(cx, null, null, new Object[] {output, input, ingredient});
    }

    /** Removes only Dynamic Brewing recipes matching a standard KubeJS recipe filter. */
    public void remove(Context cx, Object filter) {
        RecipeFilter requested = RecipeFilter.wrap(cx, filter);
        event.remove(cx, match -> BREWING_TYPE_FILTER.test(match) && requested.test(match));
    }
}
