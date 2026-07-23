package com.breakinblocks.dynamic_brewing.recipe;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.ClientBrewingRecipes;
import com.breakinblocks.dynamic_brewing.RecipeManagerRevisionAccess;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;

/** Immutable, indexed view of the brewing recipes loaded by a recipe manager. */
public final class BrewingRecipeSnapshot {
    private final RecipeManager recipeManager;
    private final boolean client;
    private final long revision;
    private final List<Entry> entries;
    private final Index inputs;
    private final Index ingredients;
    private final List<IBrewingRecipe> adapters;
    private final List<IBrewingRecipe> allRecipes;

    private BrewingRecipeSnapshot(
            Level level,
            RecipeManager recipeManager,
            long revision,
            List<RecipeHolder<BrewingRecipe>> recipes,
            List<IBrewingRecipe> neoForgeRecipes) {
        this.recipeManager = recipeManager;
        this.client = recipeManager == null;
        this.revision = revision;
        this.entries = recipes.stream().map(Entry::new).toList();
        this.inputs = Index.create(entries, entry -> entry.recipe().input());
        this.ingredients = Index.create(entries, entry -> entry.recipe().ingredient());
        this.adapters = recipes.stream()
                .map(holder -> (IBrewingRecipe) new RecipeManagerBrewingRecipe(level, holder.id()))
                .toList();
        List<IBrewingRecipe> allRecipes = new ArrayList<>(adapters.size() + neoForgeRecipes.size());
        allRecipes.addAll(adapters);
        allRecipes.addAll(neoForgeRecipes);
        this.allRecipes = List.copyOf(allRecipes);
    }

    public static BrewingRecipeSnapshot create(Level level) {
        if (level.recipeAccess() instanceof RecipeManager) {
            return create(level, List.of());
        }
        return new BrewingRecipeSnapshot(level, null, ClientBrewingRecipes.revision(),
                ClientBrewingRecipes.recipes(), List.of());
    }

    public static BrewingRecipeSnapshot create(Level level, List<IBrewingRecipe> neoForgeRecipes) {
        RecipeManager recipeManager = recipeManager(level);
        while (true) {
            long revision = revision(recipeManager);
            List<RecipeHolder<BrewingRecipe>> recipes =
                    List.copyOf(recipeManager.recipeMap().byType(DynamicBrewing.BREWING_TYPE.get()));
            if (revision == revision(recipeManager)) {
                return new BrewingRecipeSnapshot(
                        level, recipeManager, revision, recipes, neoForgeRecipes);
            }
        }
    }

    public boolean isCurrent(RecipeManager recipeManager) {
        return this.recipeManager == recipeManager && revision == revision(recipeManager);
    }

    public boolean isCurrent(Level level) {
        return client
                ? revision == ClientBrewingRecipes.revision()
                : level.recipeAccess() instanceof RecipeManager manager && isCurrent(manager);
    }

    public Optional<RecipeHolder<BrewingRecipe>> find(
            Level level, ItemStack input, ItemStack ingredient) {
        BrewingRecipeInput recipeInput = new BrewingRecipeInput(input, ingredient);
        List<Entry> inputCandidates = inputs.forStack(input);
        List<Entry> ingredientCandidates = ingredients.forStack(ingredient);
        List<Entry> candidates = inputCandidates.size() <= ingredientCandidates.size()
                ? inputCandidates
                : ingredientCandidates;

        for (Entry entry : candidates) {
            if (entry.recipe().matches(recipeInput, level)) {
                return Optional.of(entry.holder());
            }
        }
        return Optional.empty();
    }

    public boolean isInput(ItemStack stack) {
        for (Entry entry : inputs.forStack(stack)) {
            if (entry.recipe().input().test(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean isIngredient(ItemStack stack) {
        for (Entry entry : ingredients.forStack(stack)) {
            if (entry.recipe().ingredient().test(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean isContainerIngredient(ItemStack stack) {
        for (Entry entry : ingredients.forStack(stack)) {
            if (entry.changesContainer() && entry.recipe().ingredient().test(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean isPotionIngredient(ItemStack stack) {
        for (Entry entry : ingredients.forStack(stack)) {
            if (entry.changesPotion() && entry.recipe().ingredient().test(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean isBrewablePotion(Holder<Potion> potion) {
        for (Entry entry : entries) {
            if (producesPotion(entry.recipe().result(), potion)) {
                return true;
            }
        }
        return false;
    }

    public List<IBrewingRecipe> adapters() {
        return adapters;
    }

    public List<IBrewingRecipe> allRecipes() {
        return allRecipes;
    }

    public int size() {
        return entries.size();
    }

    private static long revision(RecipeManager recipeManager) {
        return recipeManager instanceof RecipeManagerRevisionAccess access
                ? access.dynamicBrewing$getRevision()
                : 0;
    }

    public static RecipeManager recipeManager(Level level) {
        if (level.recipeAccess() instanceof RecipeManager manager) {
            return manager;
        }
        throw new IllegalStateException("Dynamic Brewing recipes require a server RecipeManager");
    }

    private static boolean producesPotion(BrewingResult result, Holder<Potion> potion) {
        if (result instanceof BrewingResult.PotionOutput output) {
            return samePotion(output.potion(), potion);
        }
        if (result instanceof BrewingResult.StackOutput output) {
            return output.stack()
                    .getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                    .potion()
                    .filter(resultPotion -> samePotion(resultPotion, potion))
                    .isPresent();
        }
        return false;
    }

    private static boolean changesContainer(BrewingResult result, ItemStack[] inputs) {
        if (result instanceof BrewingResult.ContainerOutput) {
            return true;
        }
        if (result instanceof BrewingResult.StackOutput output) {
            return Arrays.stream(inputs)
                    .filter(input -> !input.isEmpty())
                    .anyMatch(input -> !output.stack().is(input.getItem()));
        }
        return false;
    }

    private static boolean changesPotion(BrewingResult result, ItemStack[] inputs) {
        if (result instanceof BrewingResult.PotionOutput) {
            return true;
        }
        if (result instanceof BrewingResult.StackOutput output) {
            return Arrays.stream(inputs)
                    .filter(input -> !input.isEmpty())
                    .anyMatch(input -> output.stack().is(input.getItem())
                            && !ItemStack.isSameItemSameComponents(output.stack(), input));
        }
        return false;
    }

    private static boolean samePotion(Holder<Potion> first, Holder<Potion> second) {
        return first.unwrapKey()
                .map(second::is)
                .orElseGet(() -> first.value().equals(second.value()));
    }

    private record Entry(
            RecipeHolder<BrewingRecipe> holder,
            boolean changesContainer,
            boolean changesPotion) {
        private Entry(RecipeHolder<BrewingRecipe> holder) {
            this(
                    holder,
                    BrewingRecipeSnapshot.changesContainer(
                            holder.value().result(), matchingStacks(holder.value().input())),
                    BrewingRecipeSnapshot.changesPotion(
                            holder.value().result(), matchingStacks(holder.value().input())));
        }

        private BrewingRecipe recipe() {
            return holder.value();
        }
    }

    private record Index(Map<Item, List<Entry>> entriesByItem, List<Entry> allEntries, boolean indexed) {
        private static Index create(List<Entry> entries, Function<Entry, Ingredient> ingredient) {
            Map<Item, List<Entry>> entriesByItem = new IdentityHashMap<>();
            boolean indexed = true;
            for (Entry entry : entries) {
                ItemStack[] matchingStacks = BrewingRecipeSnapshot.matchingStacks(ingredient.apply(entry));
                if (matchingStacks.length == 0) {
                    indexed = false;
                    continue;
                }

                var indexedItems = Collections.newSetFromMap(new IdentityHashMap<Item, Boolean>());
                for (ItemStack stack : matchingStacks) {
                    if (!stack.isEmpty() && indexedItems.add(stack.getItem())) {
                        entriesByItem.computeIfAbsent(stack.getItem(), ignored -> new ArrayList<>()).add(entry);
                    }
                }
            }
            entriesByItem.replaceAll((item, matchingEntries) -> List.copyOf(matchingEntries));
            return new Index(Collections.unmodifiableMap(entriesByItem), entries, indexed);
        }

        private List<Entry> forStack(ItemStack stack) {
            return indexed ? entriesByItem.getOrDefault(stack.getItem(), List.of()) : allEntries;
        }
    }

    private static ItemStack[] matchingStacks(Ingredient ingredient) {
        return ingredient.items().map(holder -> new ItemStack(holder.value())).toArray(ItemStack[]::new);
    }
}
