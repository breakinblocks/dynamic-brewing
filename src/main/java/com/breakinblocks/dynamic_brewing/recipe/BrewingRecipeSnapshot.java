package com.breakinblocks.dynamic_brewing.recipe;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.RecipeManagerRevisionAccess;
import java.util.ArrayList;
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
        return create(level, List.of());
    }

    public static BrewingRecipeSnapshot create(Level level, List<IBrewingRecipe> neoForgeRecipes) {
        RecipeManager recipeManager = recipeManager(level);
        while (true) {
            long revision = revision(recipeManager);
            List<RecipeHolder<BrewingRecipe>> recipes = recipeManager.getRecipes().stream()
                    .filter(holder -> holder.value().getType() == DynamicBrewing.BREWING_TYPE.get())
                    .map(BrewingRecipeSnapshot::cast)
                    .toList();
            if (revision == revision(recipeManager)) {
                return new BrewingRecipeSnapshot(
                        level, recipeManager, revision, recipes, neoForgeRecipes);
            }
        }
    }

    public boolean isCurrent(RecipeManager recipeManager) {
        return this.recipeManager == recipeManager && revision == revision(recipeManager);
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
        if (level.recipeAccess() instanceof RecipeManager recipeManager) {
            return recipeManager;
        }
        throw new IllegalStateException("Dynamic brewing recipes are only available from a server recipe manager");
    }

    @SuppressWarnings("unchecked")
    private static RecipeHolder<BrewingRecipe> cast(RecipeHolder<?> holder) {
        return (RecipeHolder<BrewingRecipe>) holder;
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

    private static boolean changesContainer(BrewingResult result, List<Holder<Item>> inputs) {
        if (result instanceof BrewingResult.ContainerOutput) {
            return true;
        }
        if (result instanceof BrewingResult.StackOutput output) {
            return inputs.stream().anyMatch(input -> !output.stack().is(input));
        }
        return false;
    }

    private static boolean changesPotion(BrewingResult result, List<Holder<Item>> inputs) {
        if (result instanceof BrewingResult.PotionOutput) {
            return true;
        }
        if (result instanceof BrewingResult.StackOutput output) {
            return inputs.stream().anyMatch(input -> output.stack().is(input));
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
                            holder.value().result(), holder.value().input().items().toList()),
                    BrewingRecipeSnapshot.changesPotion(
                            holder.value().result(), holder.value().input().items().toList()));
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
                List<Holder<Item>> matchingItems = ingredient.apply(entry).items().toList();
                if (matchingItems.isEmpty()) {
                    indexed = false;
                    continue;
                }

                var indexedItems = Collections.newSetFromMap(new IdentityHashMap<Item, Boolean>());
                for (Holder<Item> holder : matchingItems) {
                    Item item = holder.value();
                    if (indexedItems.add(item)) {
                        entriesByItem.computeIfAbsent(item, ignored -> new ArrayList<>()).add(entry);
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
}
