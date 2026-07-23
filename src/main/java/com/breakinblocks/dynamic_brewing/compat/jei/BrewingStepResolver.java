package com.breakinblocks.dynamic_brewing.compat.jei;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Resolves the shortest display path to each concrete input/output variant. */
public final class BrewingStepResolver {
    public static final int UNKNOWN = Integer.MAX_VALUE;

    private BrewingStepResolver() {}

    public static List<ResolvedVariant> resolve(
            List<RecipeHolder<BrewingRecipe>> recipes, HolderLookup.Provider registries) {
        List<MutableVariant> variants = flatten(recipes, registries);
        List<KnownStack> knownStacks = findRoots(variants);

        boolean changed;
        do {
            changed = false;
            for (MutableVariant variant : variants) {
                int candidate = variant.recipe().steps().orElseGet(
                        () -> nextStep(variant.variant().input(), knownStacks));
                if (candidate == UNKNOWN) {
                    continue;
                }

                if (candidate < variant.steps()) {
                    variant.setSteps(candidate);
                    changed = true;
                }
                changed |= addKnown(knownStacks, variant.variant().output(), candidate);
            }
        } while (changed);

        return variants.stream()
                .map(MutableVariant::toResolved)
                .toList();
    }

    private static List<MutableVariant> flatten(
            List<RecipeHolder<BrewingRecipe>> recipes, HolderLookup.Provider registries) {
        List<MutableVariant> variants = new ArrayList<>();
        for (RecipeHolder<BrewingRecipe> holder : recipes) {
            List<BrewingRecipe.DisplayVariant> displays = holder.value().displayVariants(registries);
            for (int index = 0; index < displays.size(); index++) {
                variants.add(new MutableVariant(holder.id(), holder.value(), displays.get(index), index));
            }
        }
        return variants;
    }

    private static List<KnownStack> findRoots(List<MutableVariant> variants) {
        List<KnownStack> knownStacks = new ArrayList<>();
        addKnown(knownStacks, PotionContents.createItemStack(Items.POTION, Potions.WATER), 0);

        for (MutableVariant candidate : variants) {
            boolean producedByBrewing = variants.stream()
                    .anyMatch(producer -> sameStack(producer.variant().output(), candidate.variant().input()));
            if (!producedByBrewing) {
                addKnown(knownStacks, candidate.variant().input(), 0);
            }
        }
        return knownStacks;
    }

    private static int nextStep(ItemStack input, List<KnownStack> knownStacks) {
        int inputStep = knownStacks.stream()
                .filter(entry -> sameStack(entry.stack(), input))
                .mapToInt(KnownStack::steps)
                .min()
                .orElse(UNKNOWN);
        return inputStep >= UNKNOWN - 1 ? UNKNOWN : inputStep + 1;
    }

    private static boolean addKnown(List<KnownStack> knownStacks, ItemStack stack, int steps) {
        if (stack.isEmpty() || steps == UNKNOWN) {
            return false;
        }

        for (int index = 0; index < knownStacks.size(); index++) {
            KnownStack known = knownStacks.get(index);
            if (sameStack(known.stack(), stack)) {
                if (steps < known.steps()) {
                    knownStacks.set(index, new KnownStack(stack.copy(), steps));
                    return true;
                }
                return false;
            }
        }

        knownStacks.add(new KnownStack(stack.copy(), steps));
        return true;
    }

    private static boolean sameStack(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }

    public record ResolvedVariant(
            ResourceKey<Recipe<?>> recipeId,
            BrewingRecipe recipe,
            BrewingRecipe.DisplayVariant variant,
            int variantIndex,
            int steps) {}

    private record KnownStack(ItemStack stack, int steps) {}

    private static final class MutableVariant {
        private final ResourceKey<Recipe<?>> recipeId;
        private final BrewingRecipe recipe;
        private final BrewingRecipe.DisplayVariant variant;
        private final int variantIndex;
        private int steps = UNKNOWN;

        private MutableVariant(
                ResourceKey<Recipe<?>> recipeId,
                BrewingRecipe recipe,
                BrewingRecipe.DisplayVariant variant,
                int variantIndex) {
            this.recipeId = recipeId;
            this.recipe = recipe;
            this.variant = variant;
            this.variantIndex = variantIndex;
        }

        private ResourceKey<Recipe<?>> recipeId() {
            return recipeId;
        }

        private BrewingRecipe recipe() {
            return recipe;
        }

        private BrewingRecipe.DisplayVariant variant() {
            return variant;
        }

        private int steps() {
            return steps;
        }

        private void setSteps(int steps) {
            this.steps = steps;
        }

        private ResolvedVariant toResolved() {
            return new ResolvedVariant(recipeId, recipe, variant, variantIndex, steps);
        }
    }
}
