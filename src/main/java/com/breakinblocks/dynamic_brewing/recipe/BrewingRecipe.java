package com.breakinblocks.dynamic_brewing.recipe;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public record BrewingRecipe(Ingredient input, Ingredient ingredient, BrewingResult result, Optional<Integer> steps)
        implements Recipe<BrewingRecipeInput> {
    public static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "brewing");

    public BrewingRecipe(Ingredient input, Ingredient ingredient, ItemStack result, Optional<Integer> steps) {
        this(input, ingredient, new BrewingResult.StackOutput(result), steps);
    }

    @Override
    public boolean matches(BrewingRecipeInput input, Level level) {
        return this.input.test(input.container()) && this.ingredient.test(input.ingredient());
    }

    @Override
    public ItemStack assemble(BrewingRecipeInput input, HolderLookup.Provider registries) {
        return result.assemble(input.container());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.preview();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        ingredients.add(input);
        ingredients.add(ingredient);
        return ingredients;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(Items.BREWING_STAND);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return DynamicBrewing.BREWING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return DynamicBrewing.BREWING_TYPE.get();
    }

    public List<DisplayVariant> displayVariants(HolderLookup.Provider registries) {
        return result.displayInputs(input, registries).stream()
                .filter(input::test)
                .map(stack -> new DisplayVariant(stack, result.assemble(stack)))
                .filter(variant -> !variant.output().isEmpty())
                .toList();
    }

    public record DisplayVariant(ItemStack input, ItemStack output) {
        public DisplayVariant {
            input = input.copy();
            output = output.copy();
        }
    }
}
