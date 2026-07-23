package com.breakinblocks.dynamic_brewing.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** Slot 0 is the bottle/container; slot 1 is the brewing catalyst. */
public record BrewingRecipeInput(ItemStack container, ItemStack ingredient) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return switch (index) {
            case 0 -> container;
            case 1 -> ingredient;
            default -> throw new IllegalArgumentException("No brewing input at index " + index);
        };
    }

    @Override
    public int size() {
        return 2;
    }
}
