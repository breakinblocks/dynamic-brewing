package com.breakinblocks.dynamic_brewing.recipe;

import java.lang.ref.WeakReference;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;

/** Reload-safe NeoForge view of a recipe managed by Minecraft's recipe manager. */
public final class RecipeManagerBrewingRecipe implements IBrewingRecipe {
    private final WeakReference<Level> level;
    private final ResourceKey<Recipe<?>> id;

    public RecipeManagerBrewingRecipe(Level level, ResourceKey<Recipe<?>> id) {
        this.level = new WeakReference<>(level);
        this.id = id;
    }

    @Override
    public boolean isInput(ItemStack input) {
        return recipe().map(recipe -> recipe.input().test(input)).orElse(false);
    }

    @Override
    public boolean isIngredient(ItemStack ingredient) {
        return recipe().map(recipe -> recipe.ingredient().test(ingredient)).orElse(false);
    }

    @Override
    public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
        if (input.isEmpty() || input.getCount() != 1 || ingredient.isEmpty()) {
            return ItemStack.EMPTY;
        }

        Level currentLevel = level.get();
        Optional<BrewingRecipe> recipe = recipe();
        if (currentLevel == null || recipe.isEmpty()) {
            return ItemStack.EMPTY;
        }

        BrewingRecipe value = recipe.get();
        BrewingRecipeInput recipeInput = new BrewingRecipeInput(input, ingredient);
        return value.matches(recipeInput, currentLevel)
                ? value.assemble(recipeInput, currentLevel.registryAccess())
                : ItemStack.EMPTY;
    }

    public ResourceKey<Recipe<?>> id() {
        return id;
    }

    private Optional<BrewingRecipe> recipe() {
        Level currentLevel = level.get();
        if (currentLevel == null) {
            return Optional.empty();
        }

        return BrewingRecipeSnapshot.recipeManager(currentLevel).byKey(id)
                .filter(holder -> holder.value() instanceof BrewingRecipe)
                .map(holder -> (BrewingRecipe) holder.value());
    }
}
