package com.breakinblocks.dynamic_brewing.compat.jei;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.network.ClientBrewingRecipeCache;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class DynamicBrewingJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "brewing");

    private final List<IJeiBrewingRecipe> visibleRecipes = new ArrayList<>();
    private IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        rebuildVisibleRecipes();
        registration.addRecipes(RecipeTypes.BREWING, visibleRecipes);
    }

    private void rebuildVisibleRecipes() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            visibleRecipes.clear();
            return;
        }

        List<RecipeHolder<BrewingRecipe>> displayRecipes =
                new ArrayList<>(ClientBrewingRecipeCache.recipes());
        int neoForgeIndex = 0;
        for (var recipe : level.potionBrewing().getRecipes()) {
            if (recipe instanceof net.neoforged.neoforge.common.brewing.BrewingRecipe simpleRecipe) {
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                        DynamicBrewing.MOD_ID, "jei/neoforge/" + neoForgeIndex++);
                displayRecipes.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, id), new BrewingRecipe(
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
            List<ItemStack> ingredients = recipe.ingredient().items()
                    .map(ItemStack::new)
                    .filter(stack -> !stack.isEmpty())
                    .toList();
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

    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        ClientBrewingRecipeCache.setReloadListener(this::recipesReloaded);
        updateVisibility();
    }

    private void recipesReloaded() {
        if (runtime == null || Minecraft.getInstance().level == null) {
            return;
        }

        List<IJeiBrewingRecipe> previousRecipes = List.copyOf(visibleRecipes);
        rebuildVisibleRecipes();
        var recipeManager = runtime.getRecipeManager();
        recipeManager.hideRecipes(RecipeTypes.BREWING, previousRecipes);
        recipeManager.addRecipes(RecipeTypes.BREWING, visibleRecipes);
        updateVisibility();
    }

    private void updateVisibility() {
        var recipeManager = runtime.getRecipeManager();
        List<IJeiBrewingRecipe> allBrewingRecipes = recipeManager
                .createRecipeLookup(RecipeTypes.BREWING)
                .includeHidden()
                .get()
                .toList();

        recipeManager.hideRecipes(RecipeTypes.BREWING, allBrewingRecipes);
        recipeManager.unhideRecipes(RecipeTypes.BREWING, visibleRecipes);
    }

    private static ResourceLocation jeiUid(ResourceLocation recipeId, int variantIndex) {
        return ResourceLocation.fromNamespaceAndPath(
                DynamicBrewing.MOD_ID,
                "jei/" + recipeId.getNamespace() + "/" + recipeId.getPath() + "/" + variantIndex);
    }

    private record DynamicJeiBrewingRecipe(
            List<ItemStack> ingredients,
            List<ItemStack> potionInputs,
            ItemStack potionOutput,
            int brewingSteps,
            ResourceLocation uid) implements IJeiBrewingRecipe {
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
        public ResourceLocation getUid() {
            return uid;
        }
    }
}
