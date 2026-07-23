package com.breakinblocks.dynamic_brewing.gametest;

import com.breakinblocks.dynamic_brewing.BrewingHooks;
import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.PotionBrewingAccess;
import com.breakinblocks.dynamic_brewing.RecipeManagerRevisionAccess;
import com.breakinblocks.dynamic_brewing.compat.jei.BrewingStepResolver;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeInput;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeSnapshot;
import com.breakinblocks.dynamic_brewing.recipe.RecipeManagerBrewingRecipe;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(DynamicBrewing.MOD_ID)
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = DynamicBrewing.MOD_ID)
public final class BrewingGameTests {
    private static final BlockPos STAND_POS = new BlockPos(1, 1, 1);
    private static final ResourceLocation AWKWARD_RECIPE =
            ResourceLocation.withDefaultNamespace("brewing/base/awkward");
    private static final ResourceLocation FIRE_RESISTANCE_RECIPE =
            ResourceLocation.withDefaultNamespace("brewing/awkward/fire_resistance");
    private static final ResourceLocation CUSTOM_RECIPE =
            ResourceLocation.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "brewing/apples/apple_to_diamond");

    private BrewingGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void recipeManagerContainsBrewingRecipes(GameTestHelper helper) {
        List<RecipeHolder<BrewingRecipe>> recipes = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(DynamicBrewing.BREWING_TYPE.get());

        helper.assertValueEqual(recipes.size(), 66, "loaded Dynamic Brewing recipe count");
        helper.assertValueEqual(
                BuiltInRegistries.RECIPE_TYPE.getKey(DynamicBrewing.BREWING_TYPE.get()),
                BrewingRecipe.ID,
                "registered recipe type id");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(AWKWARD_RECIPE).isPresent(),
                "Missing built-in datapack recipe " + AWKWARD_RECIPE);
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(CUSTOM_RECIPE).isPresent(),
                "Missing custom datapack recipe " + CUSTOM_RECIPE);

        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        helper.assertTrue(
                BrewingHooks.find(helper.getLevel(), water, new ItemStack(Items.NETHER_WART)).isPresent(),
                "Loaded Awkward recipe did not component-match a Water Potion");
        BrewingStandBlockEntity stand = populatedStand(helper, new ItemStack(Items.APPLE), new ItemStack(Items.STICK));
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        BrewingStandMenu menu = new BrewingStandMenu(
                1, player.getInventory(), stand, new SimpleContainerData(2));
        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(Items.APPLE)),
                "Brewing Stand GUI rejected custom Apple input");
        helper.assertTrue(menu.getSlot(3).mayPlace(new ItemStack(Items.STICK)),
                "Brewing Stand GUI rejected custom Stick ingredient");
        helper.assertTrue(menu.getSlot(1).mayPlace(new ItemStack(Items.GLASS_BOTTLE)),
                "Brewing Stand GUI rejected a vanilla Glass Bottle");
        helper.assertTrue(stand.canPlaceItem(1, new ItemStack(Items.GLASS_BOTTLE)),
                "Brewing Stand automation rejected a vanilla Glass Bottle");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void stepsUseShortestPathRegardlessOfRecipeOrder(GameTestHelper helper) {
        RecipeHolder<BrewingRecipe> rootToGold = graphRecipe("root_to_gold", Items.APPLE, Items.GOLD_INGOT);
        RecipeHolder<BrewingRecipe> goldToIron = graphRecipe("gold_to_iron", Items.GOLD_INGOT, Items.IRON_INGOT);
        RecipeHolder<BrewingRecipe> ironToDiamond = graphRecipe("iron_to_diamond", Items.IRON_INGOT, Items.DIAMOND);
        RecipeHolder<BrewingRecipe> diamondToEmerald = graphRecipe("diamond_to_emerald", Items.DIAMOND, Items.EMERALD);
        RecipeHolder<BrewingRecipe> shortcutToDiamond = graphRecipe("shortcut_to_diamond", Items.CARROT, Items.DIAMOND);

        List<BrewingStepResolver.ResolvedVariant> variants = BrewingStepResolver.resolve(List.of(
                rootToGold,
                goldToIron,
                ironToDiamond,
                diamondToEmerald,
                shortcutToDiamond), helper.getLevel().registryAccess());

        int emeraldSteps = variants.stream()
                .filter(variant -> variant.recipeId().equals(diamondToEmerald.id()))
                .findFirst()
                .orElseThrow()
                .steps();
        helper.assertValueEqual(emeraldSteps, 2, "shortest JEI brewing path");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void supportsEveryPotionContainerAndGenericConversions(GameTestHelper helper) {
        ItemStack splashAwkward = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.AWKWARD);
        ItemStack splashFireResistance = BrewingHooks.mix(
                helper.getLevel(), new ItemStack(Items.MAGMA_CREAM), splashAwkward);
        assertPotion(helper, splashFireResistance, Items.SPLASH_POTION, Potions.FIRE_RESISTANCE);

        ItemStack lingeringAwkward = PotionContents.createItemStack(Items.LINGERING_POTION, Potions.AWKWARD);
        ItemStack lingeringFireResistance = BrewingHooks.mix(
                helper.getLevel(), new ItemStack(Items.MAGMA_CREAM), lingeringAwkward);
        assertPotion(helper, lingeringFireResistance, Items.LINGERING_POTION, Potions.FIRE_RESISTANCE);

        ItemStack luck = PotionContents.createItemStack(Items.POTION, Potions.LUCK);
        ItemStack splashLuck = BrewingHooks.mix(helper.getLevel(), new ItemStack(Items.GUNPOWDER), luck);
        assertPotion(helper, splashLuck, Items.SPLASH_POTION, Potions.LUCK);

        ItemStack lingeringLuck = BrewingHooks.mix(
                helper.getLevel(), new ItemStack(Items.DRAGON_BREATH), splashLuck);
        assertPotion(helper, lingeringLuck, Items.LINGERING_POTION, Potions.LUCK);

        Holder<Potion> customPotion = Holder.direct(new Potion("dynamic_brewing_test"));
        ItemStack customPotionStack = PotionContents.createItemStack(Items.POTION, customPotion);
        ItemStack customSplash = BrewingHooks.mix(
                helper.getLevel(), new ItemStack(Items.GUNPOWDER), customPotionStack);
        assertPotion(helper, customSplash, Items.SPLASH_POTION, customPotion);

        List<BrewingStepResolver.ResolvedVariant> variants = BrewingStepResolver.resolve(
                helper.getLevel().getRecipeManager().getAllRecipesFor(DynamicBrewing.BREWING_TYPE.get()),
                helper.getLevel().registryAccess());
        assertStep(helper, variants, Items.POTION, 2);
        assertStep(helper, variants, Items.SPLASH_POTION, 3);
        assertStep(helper, variants, Items.LINGERING_POTION, 4);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void fallsBackToNeoForgeBrewingRecipes(GameTestHelper helper) {
        ItemStack input = new ItemStack(Items.BAKED_POTATO);
        ItemStack ingredient = new ItemStack(Items.BONE);

        helper.assertTrue(BrewingHooks.find(helper.getLevel(), input, ingredient).isEmpty(),
                "NeoForge fallback test unexpectedly matched a datapack recipe");
        helper.assertTrue(BrewingHooks.isInput(helper.getLevel(), input),
                "NeoForge recipe input was rejected");
        helper.assertTrue(BrewingHooks.isIngredient(helper.getLevel(), ingredient),
                "NeoForge recipe ingredient was rejected");
        helper.assertTrue(BrewingHooks.hasMix(helper.getLevel(), input, ingredient),
                "NeoForge recipe was not detected");
        helper.assertTrue(BrewingHooks.mix(helper.getLevel(), ingredient, input).is(Items.NETHER_STAR),
                "NeoForge recipe output was not used");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void potionBrewingApiUsesRecipeManager(GameTestHelper helper) {
        PotionBrewing brewing = helper.getLevel().potionBrewing();
        ItemStack apple = new ItemStack(Items.APPLE);
        ItemStack stick = new ItemStack(Items.STICK);

        helper.assertTrue(brewing.isInput(apple),
                "PotionBrewing rejected a datapack-only input");
        helper.assertTrue(brewing.isIngredient(stick),
                "PotionBrewing rejected a datapack-only ingredient");
        helper.assertTrue(brewing.hasMix(apple, stick),
                "PotionBrewing did not find a datapack-only recipe");
        helper.assertTrue(brewing.mix(stick, apple).is(Items.DIAMOND),
                "PotionBrewing did not assemble the datapack-only output");

        ItemStack splashAwkward = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.AWKWARD);
        helper.assertTrue(brewing.hasPotionMix(splashAwkward, new ItemStack(Items.MAGMA_CREAM)),
                "PotionBrewing.hasPotionMix did not use the datapack potion transformation");
        helper.assertTrue(brewing.isPotionIngredient(new ItemStack(Items.MAGMA_CREAM)),
                "PotionBrewing.isPotionIngredient did not use datapack recipes");
        helper.assertTrue(brewing.hasContainerMix(
                        PotionContents.createItemStack(Items.POTION, Potions.LUCK),
                        new ItemStack(Items.GUNPOWDER)),
                "PotionBrewing.hasContainerMix did not use the generic datapack conversion");
        helper.assertTrue(brewing.isContainerIngredient(new ItemStack(Items.GUNPOWDER)),
                "PotionBrewing.isContainerIngredient did not use datapack recipes");

        helper.assertTrue(brewing.getRecipes().stream()
                        .filter(RecipeManagerBrewingRecipe.class::isInstance)
                        .map(RecipeManagerBrewingRecipe.class::cast)
                        .anyMatch(recipe -> recipe.id().equals(CUSTOM_RECIPE)),
                "PotionBrewing.getRecipes did not expose the datapack recipe adapter");

        ItemStack bakedPotato = new ItemStack(Items.BAKED_POTATO);
        ItemStack bone = new ItemStack(Items.BONE);
        helper.assertTrue(brewing.hasMix(bakedPotato, bone),
                "PotionBrewing lost its NeoForge recipe fallback");
        helper.assertTrue(brewing.mix(bone, bakedPotato).is(Items.NETHER_STAR),
                "PotionBrewing did not assemble the NeoForge fallback recipe");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void snapshotIsReusedAndRecipeReplacementIsVersioned(GameTestHelper helper) {
        PotionBrewingAccess brewing = (PotionBrewingAccess) helper.getLevel().potionBrewing();
        BrewingRecipeSnapshot first = brewing.dynamicBrewing$getSnapshot(helper.getLevel());
        BrewingRecipeSnapshot second = brewing.dynamicBrewing$getSnapshot(helper.getLevel());

        helper.assertTrue(first == second, "Unchanged recipes rebuilt the brewing snapshot");
        helper.assertValueEqual(first.size(), 66, "indexed brewing recipe count");
        helper.assertTrue(first.find(
                        helper.getLevel(), new ItemStack(Items.APPLE), new ItemStack(Items.STICK))
                        .isPresent(),
                "Snapshot index did not find the datapack-only recipe");

        RecipeManager clientStyleManager = new RecipeManager(helper.getLevel().registryAccess());
        RecipeManagerRevisionAccess revisions = (RecipeManagerRevisionAccess) clientStyleManager;
        long before = revisions.dynamicBrewing$getRevision();
        clientStyleManager.replaceRecipes(List.of());
        helper.assertValueEqual(
                revisions.dynamicBrewing$getRevision(), before + 1, "recipe replacement revision");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 450)
    public static void brewsAwkwardPotionFromDatapack(GameTestHelper helper) {
        BrewingStandBlockEntity stand = populatedStand(helper,
                PotionContents.createItemStack(Items.POTION, Potions.WATER), new ItemStack(Items.NETHER_WART));
        assertRecipePresent(helper, stand.getItem(0), stand.getItem(3), "Water + Nether Wart");

        helper.succeedWhen(() -> {
            ItemStack result = stand.getItem(0);
            PotionContents contents = result.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            helper.assertTrue(result.is(Items.POTION), "Expected potion output, found " + result);
            helper.assertTrue(contents.is(Potions.AWKWARD),
                    "Expected minecraft:awkward, found potion contents " + contents);
            helper.assertTrue(stand.getItem(3).isEmpty(), "Nether Wart was not consumed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void missingRecipeDoesNotBrew(GameTestHelper helper) {
        ItemStack original = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        BrewingStandBlockEntity stand = populatedStand(helper, original.copy(), new ItemStack(Items.STICK));
        helper.assertTrue(BrewingHooks.find(helper.getLevel(), original, stand.getItem(3)).isEmpty(),
                "Test precondition failed: Water + Stick unexpectedly has a recipe");

        helper.runAfterDelay(40, () -> {
            helper.assertTrue(ItemStack.isSameItemSameComponents(original, stand.getItem(0)),
                    "Input changed without a recipe: " + stand.getItem(0));
            helper.assertValueEqual(stand.getItem(3).getCount(), 1, "unmatched catalyst count");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 450)
    public static void executesCustomComponentOutputRecipe(GameTestHelper helper) {
        BrewingStandBlockEntity stand = populatedStand(helper,
                new ItemStack(Items.APPLE), new ItemStack(Items.STICK));
        assertRecipePresent(helper, stand.getItem(0), stand.getItem(3), "Apple + Stick");

        helper.succeedWhen(() -> {
            ItemStack result = stand.getItem(0);
            helper.assertTrue(result.is(Items.DIAMOND), "Expected custom Diamond output, found " + result);
            helper.assertValueEqual(result.get(DataComponents.CUSTOM_NAME),
                    Component.literal("Data-brewed Diamond"), "custom output name component");
            helper.assertTrue(stand.getItem(3).isEmpty(), "Stick catalyst was not consumed");
        });
    }

    private static BrewingStandBlockEntity populatedStand(GameTestHelper helper, ItemStack input,
                                                            ItemStack ingredient) {
        helper.setBlock(STAND_POS, Blocks.BREWING_STAND);
        BrewingStandBlockEntity stand = helper.getBlockEntity(STAND_POS);
        helper.assertTrue(stand != null, "Brewing stand block entity was not created");
        stand.setItem(0, input);
        stand.setItem(3, ingredient);
        stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
        stand.setChanged();
        return stand;
    }

    private static void assertRecipePresent(GameTestHelper helper, ItemStack input, ItemStack ingredient,
                                             String description) {
        BrewingRecipeInput recipeInput = new BrewingRecipeInput(input, ingredient);
        var recipe = helper.getLevel().getRecipeManager()
                .getRecipeFor(DynamicBrewing.BREWING_TYPE.get(), recipeInput, helper.getLevel());
        helper.assertTrue(
                recipe.isPresent(),
                description + " is absent from RecipeManager or did not match components");
    }

    private static void assertPotion(
            GameTestHelper helper,
            ItemStack stack,
            Item item,
            Holder<Potion> potion) {
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        helper.assertTrue(stack.is(item), "Expected " + item + ", found " + stack);
        helper.assertTrue(contents.is(potion), "Expected " + potion + ", found " + contents);
    }

    private static void assertStep(
            GameTestHelper helper,
            List<BrewingStepResolver.ResolvedVariant> variants,
            Item inputItem,
            int expectedSteps) {
        int steps = variants.stream()
                .filter(variant -> variant.recipeId().equals(FIRE_RESISTANCE_RECIPE))
                .filter(variant -> variant.variant().input().is(inputItem))
                .filter(variant -> variant.variant().input()
                        .getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                        .is(Potions.AWKWARD))
                .findFirst()
                .orElseThrow()
                .steps();
        helper.assertValueEqual(steps, expectedSteps, inputItem + " JEI brewing steps");
    }

    @SubscribeEvent
    public static void registerNeoForgeTestRecipe(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addRecipe(
                Ingredient.of(Items.BAKED_POTATO),
                Ingredient.of(Items.BONE),
                new ItemStack(Items.NETHER_STAR));
    }

    private static RecipeHolder<BrewingRecipe> graphRecipe(String path, Item input, Item output) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "test/" + path);
        BrewingRecipe recipe = new BrewingRecipe(
                Ingredient.of(input),
                Ingredient.of(Items.STICK),
                new ItemStack(output),
                Optional.empty());
        return new RecipeHolder<>(id, recipe);
    }
}
