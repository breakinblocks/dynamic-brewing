package com.breakinblocks.dynamic_brewing.mixin.kubejs;

import com.breakinblocks.dynamic_brewing.compat.kubejs.BrewingRecipeActions;
import dev.latvian.mods.kubejs.recipe.RecipesKubeEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = RecipesKubeEvent.class, remap = false)
abstract class RecipesKubeEventMixin {
    @Unique
    private BrewingRecipeActions dynamicBrewing$actions;

    public BrewingRecipeActions getBrewing() {
        if (dynamicBrewing$actions == null) {
            dynamicBrewing$actions = new BrewingRecipeActions((RecipesKubeEvent) (Object) this);
        }
        return dynamicBrewing$actions;
    }
}
