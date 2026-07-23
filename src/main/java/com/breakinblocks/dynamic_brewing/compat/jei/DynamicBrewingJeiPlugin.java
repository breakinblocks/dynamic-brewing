package com.breakinblocks.dynamic_brewing.compat.jei;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.ClientBrewingRecipes;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.vanilla.IJeiBrewingRecipe;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.Recipe;

@JeiPlugin
public final class DynamicBrewingJeiPlugin implements IModPlugin {
    private static final Identifier UID =
            Identifier.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "brewing");

    private final List<IJeiBrewingRecipe> visibleRecipes = new ArrayList<>();

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        List<RecipeHolder<BrewingRecipe>> loadedRecipes = ClientBrewingRecipes.recipes();
        List<RecipeHolder<BrewingRecipe>> displayRecipes = new ArrayList<>(loadedRecipes);
        int neoForgeIndex = 0;
        for (var recipe : level.potionBrewing().getRecipes()) {
            if (recipe instanceof net.neoforged.neoforge.common.brewing.BrewingRecipe simpleRecipe) {
                ResourceKey<Recipe<?>> id = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(
                        DynamicBrewing.MOD_ID, "jei/neoforge/" + neoForgeIndex++));
                displayRecipes.add(new RecipeHolder<>(id, new BrewingRecipe(
                        simpleRecipe.getInput(),
                        simpleRecipe.getIngredient(),
                        simpleRecipe.getOutput(),
                        Optional.empty())));
            }
        }

        List<BrewingStepResolver.ResolvedVariant> variants =
                BrewingStepResolver.resolve(displayRecipes, level.registryAccess());

        visibleRecipes.clear();
        for (BrewingStepResolver.ResolvedVariant resolved : variants) {
            BrewingRecipe recipe = resolved.recipe();
            List<ItemStack> ingredients = recipe.ingredient().display()
                    .resolveForStacks(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(level));
            ItemStack input = resolved.variant().input();
            ItemStack output = resolved.variant().output();

            if (input.isEmpty() || ingredients.isEmpty() || output.isEmpty()) {
                continue;
            }

            visibleRecipes.add(new DynamicJeiBrewingRecipe(
                    ingredients,
                    List.of(input),
                    output,
                    resolved.steps(),
                    jeiUid(resolved.recipeId(), resolved.variantIndex())));
        }

        registration.addRecipes(RecipeTypes.BREWING, visibleRecipes);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        var recipeManager = jeiRuntime.getRecipeManager();
        List<IJeiBrewingRecipe> allBrewingRecipes = recipeManager
                .createRecipeLookup(RecipeTypes.BREWING)
                .includeHidden()
                .get()
                .toList();

        recipeManager.hideRecipes(RecipeTypes.BREWING, allBrewingRecipes);
        recipeManager.unhideRecipes(RecipeTypes.BREWING, visibleRecipes);
    }

    private static Identifier jeiUid(ResourceKey<Recipe<?>> recipeId, int variantIndex) {
        Identifier id = recipeId.identifier();
        return Identifier.fromNamespaceAndPath(
                DynamicBrewing.MOD_ID,
                "jei/" + id.getNamespace() + "/" + id.getPath() + "/" + variantIndex);
    }

    private record DynamicJeiBrewingRecipe(
            List<ItemStack> ingredients,
            List<ItemStack> potionInputs,
            ItemStack potionOutput,
            int brewingSteps,
            Identifier uid) implements IJeiBrewingRecipe {
        private DynamicJeiBrewingRecipe {
            ingredients = List.copyOf(ingredients);
            potionInputs = List.copyOf(potionInputs);
            potionOutput = potionOutput.copy();
        }

        @Override
        public List<ItemStack> getIngredients() {
            return ingredients;
        }

        @Override
        public List<ItemStack> getPotionInputs() {
            return potionInputs;
        }

        @Override
        public ItemStack getPotionOutput() {
            return potionOutput;
        }

        @Override
        public int getBrewingSteps() {
            return brewingSteps;
        }

        @Override
        public Identifier getUid() {
            return uid;
        }
    }
}
