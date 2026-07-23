package com.breakinblocks.dynamic_brewing;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeInput;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeSnapshot;
import com.breakinblocks.dynamic_brewing.recipe.RecipeManagerBrewingRecipe;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;

public final class BrewingHooks {
    private BrewingHooks() {}

    public static Optional<RecipeHolder<BrewingRecipe>> find(
            Level level, ItemStack input, ItemStack ingredient) {
        return snapshot(level).find(level, input, ingredient);
    }

    public static boolean hasMix(Level level, ItemStack input, ItemStack ingredient) {
        return find(level, input, ingredient).isPresent()
                || !findNeoForgeOutput(level, input, ingredient).isEmpty();
    }

    public static boolean hasContainerMix(Level level, ItemStack input, ItemStack ingredient) {
        return find(level, input, ingredient)
                .map(holder -> holder.value().assemble(
                        new BrewingRecipeInput(input, ingredient), level.registryAccess()))
                .filter(output -> !output.isEmpty() && !output.is(input.getItem()))
                .isPresent();
    }

    public static boolean hasPotionMix(Level level, ItemStack input, ItemStack ingredient) {
        return find(level, input, ingredient)
                .map(holder -> holder.value().assemble(
                        new BrewingRecipeInput(input, ingredient), level.registryAccess()))
                .filter(output -> output.is(input.getItem()))
                .filter(output -> !ItemStack.isSameItemSameComponents(output, input))
                .isPresent();
    }

    public static ItemStack mix(Level level, ItemStack ingredient, ItemStack input) {
        Optional<RecipeHolder<BrewingRecipe>> dataRecipe = find(level, input, ingredient);
        if (dataRecipe.isPresent()) {
            return dataRecipe.get().value().assemble(
                    new BrewingRecipeInput(input, ingredient), level.registryAccess());
        }

        ItemStack neoForgeOutput = findNeoForgeOutput(level, input, ingredient);
        return neoForgeOutput.isEmpty() ? input.copy() : neoForgeOutput;
    }

    public static boolean isIngredient(Level level, ItemStack stack) {
        if (snapshot(level).isIngredient(stack)) {
            return true;
        }
        for (IBrewingRecipe recipe : neoForgeRecipes(level)) {
            if (recipe.isIngredient(stack)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isContainerIngredient(Level level, ItemStack stack) {
        return snapshot(level).isContainerIngredient(stack);
    }

    public static boolean isPotionIngredient(Level level, ItemStack stack) {
        return snapshot(level).isPotionIngredient(stack);
    }

    public static boolean isInput(Level level, ItemStack stack) {
        if (snapshot(level).isInput(stack)) {
            return true;
        }
        for (IBrewingRecipe recipe : neoForgeRecipes(level)) {
            if (recipe.isInput(stack)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isBrewablePotion(Level level, Holder<Potion> potion) {
        return snapshot(level).isBrewablePotion(potion);
    }

    public static List<IBrewingRecipe> recipeManagerAdapters(Level level) {
        return snapshot(level).adapters();
    }

    private static ItemStack findNeoForgeOutput(Level level, ItemStack input, ItemStack ingredient) {
        if (input.isEmpty() || input.getCount() != 1 || ingredient.isEmpty()) {
            return ItemStack.EMPTY;
        }

        for (IBrewingRecipe recipe : neoForgeRecipes(level)) {
            ItemStack output = recipe.getOutput(input, ingredient);
            if (!output.isEmpty()) {
                return output;
            }
        }
        return ItemStack.EMPTY;
    }

    private static List<IBrewingRecipe> neoForgeRecipes(Level level) {
        PotionBrewing brewing = level.potionBrewing();
        if (brewing instanceof PotionBrewingAccess access) {
            return access.dynamicBrewing$getNeoForgeRecipes();
        }
        return brewing.getRecipes().stream()
                .filter(recipe -> !(recipe instanceof RecipeManagerBrewingRecipe))
                .toList();
    }

    private static BrewingRecipeSnapshot snapshot(Level level) {
        PotionBrewing brewing = level.potionBrewing();
        return brewing instanceof PotionBrewingAccess access
                ? access.dynamicBrewing$getSnapshot(level)
                : BrewingRecipeSnapshot.create(level);
    }
}
