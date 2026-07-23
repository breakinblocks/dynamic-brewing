package com.breakinblocks.dynamic_brewing.compat.kubejs;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.ItemStackComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public final class DynamicBrewingKubeJsPlugin implements KubeJSPlugin {
    private static final RecipeKey<ItemStack> RESULT = ItemStackComponent.ITEM_STACK.outputKey("result");
    private static final RecipeKey<Ingredient> INPUT = IngredientComponent.INGREDIENT.inputKey("input");
    private static final RecipeKey<Ingredient> INGREDIENT = IngredientComponent.INGREDIENT.inputKey("ingredient");
    private static final RecipeKey<Integer> STEPS =
            NumberComponent.NON_NEGATIVE_INT.otherKey("steps").defaultOptional();

    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
        registry.register(BrewingRecipe.ID, new RecipeSchema(RESULT, INPUT, INGREDIENT, STEPS)
                .uniqueIds(List.of(RESULT, INPUT, INGREDIENT)));
    }
}
