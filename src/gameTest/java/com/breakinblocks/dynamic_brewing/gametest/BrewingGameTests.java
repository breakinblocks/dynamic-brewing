package com.breakinblocks.dynamic_brewing.gametest;

import com.breakinblocks.dynamic_brewing.BrewingHooks;
import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.PotionBrewingAccess;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeInput;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeSnapshot;
import com.breakinblocks.dynamic_brewing.recipe.RecipeManagerBrewingRecipe;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.BuiltinTestFunctions;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@EventBusSubscriber(modid = DynamicBrewing.MOD_ID)
public final class BrewingGameTests {
    private static final BlockPos STAND_POS = new BlockPos(1, 1, 1);
    private static final ResourceLocation AWKWARD_RECIPE =
            ResourceLocation.withDefaultNamespace("brewing/base/awkward");
    private static final ResourceLocation CUSTOM_RECIPE =
            ResourceLocation.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "brewing/apples/apple_to_diamond");

    private BrewingGameTests() {}

    @EventBusSubscriber(modid = DynamicBrewing.MOD_ID)
    public static final class Registration {
        private Registration() {}

        @SubscribeEvent
        public static void registerTests(RegisterGameTestsEvent event) {
            Holder<TestEnvironmentDefinition> environment = event.registerEnvironment(
                    id("environment"), new TestEnvironmentDefinition.AllOf());
            register(event, environment, "recipe_manager_contains_brewing_recipes", 20,
                    BrewingGameTests::recipeManagerContainsBrewingRecipes);
            register(event, environment, "supports_every_potion_container_and_generic_conversions", 20,
                    BrewingGameTests::supportsEveryPotionContainerAndGenericConversions);
            register(event, environment, "falls_back_to_neoforge_brewing_recipes", 20,
                    BrewingGameTests::fallsBackToNeoForgeBrewingRecipes);
            register(event, environment, "potion_brewing_api_uses_recipe_manager", 20,
                    BrewingGameTests::potionBrewingApiUsesRecipeManager);
            register(event, environment, "snapshot_is_reused", 20,
                    BrewingGameTests::snapshotIsReused);
            register(event, environment, "brews_awkward_potion_from_datapack", 450,
                    BrewingGameTests::brewsAwkwardPotionFromDatapack);
            register(event, environment, "missing_recipe_does_not_brew", 80,
                    BrewingGameTests::missingRecipeDoesNotBrew);
            register(event, environment, "executes_custom_component_output_recipe", 450,
                    BrewingGameTests::executesCustomComponentOutputRecipe);
        }

        private static void register(
                RegisterGameTestsEvent event,
                Holder<TestEnvironmentDefinition> environment,
                String name,
                int maxTicks,
                Consumer<GameTestHelper> function) {
            ResourceLocation id = id(name);
            TestData<Holder<TestEnvironmentDefinition>> data = new TestData<>(
                    environment, id("empty"), maxTicks, 0, true, Rotation.NONE);
            event.registerTest(id, new FunctionGameTestInstance(BuiltinTestFunctions.ALWAYS_PASS, data) {
                @Override
                public void run(GameTestHelper helper) {
                    function.accept(helper);
                }
            });
        }
    }
    public static void recipeManagerContainsBrewingRecipes(GameTestHelper helper) {
        List<RecipeHolder<BrewingRecipe>> recipes = brewingRecipes(helper);

        assertValueEqual(helper, recipes.size(), 66, "loaded Dynamic Brewing recipe count");
        assertValueEqual(helper,
                BuiltInRegistries.RECIPE_TYPE.getKey(DynamicBrewing.BREWING_TYPE.get()),
                BrewingRecipe.ID,
                "registered recipe type id");
        assertTrue(helper, recipeManager(helper).byKey(recipeKey(AWKWARD_RECIPE)).isPresent(),
                "Missing built-in datapack recipe " + AWKWARD_RECIPE);
        assertTrue(helper, recipeManager(helper).byKey(recipeKey(CUSTOM_RECIPE)).isPresent(),
                "Missing custom datapack recipe " + CUSTOM_RECIPE);

        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        assertTrue(helper,
                BrewingHooks.find(helper.getLevel(), water, new ItemStack(Items.NETHER_WART)).isPresent(),
                "Loaded Awkward recipe did not component-match a Water Potion");
        BrewingStandBlockEntity stand = populatedStand(helper, new ItemStack(Items.APPLE), new ItemStack(Items.STICK));
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        BrewingStandMenu menu = new BrewingStandMenu(
                1, player.getInventory(), stand, new SimpleContainerData(2));
        assertTrue(helper, menu.getSlot(0).mayPlace(new ItemStack(Items.APPLE)),
                "Brewing Stand GUI rejected custom Apple input");
        assertTrue(helper, menu.getSlot(3).mayPlace(new ItemStack(Items.STICK)),
                "Brewing Stand GUI rejected custom Stick ingredient");
        assertTrue(helper, menu.getSlot(1).mayPlace(new ItemStack(Items.GLASS_BOTTLE)),
                "Brewing Stand GUI rejected a vanilla Glass Bottle");
        assertTrue(helper, stand.canPlaceItem(1, new ItemStack(Items.GLASS_BOTTLE)),
                "Brewing Stand automation rejected a vanilla Glass Bottle");
        helper.succeed();
    }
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

        helper.succeed();
    }
    public static void fallsBackToNeoForgeBrewingRecipes(GameTestHelper helper) {
        ItemStack input = new ItemStack(Items.BAKED_POTATO);
        ItemStack ingredient = new ItemStack(Items.BONE);

        assertTrue(helper, BrewingHooks.find(helper.getLevel(), input, ingredient).isEmpty(),
                "NeoForge fallback test unexpectedly matched a datapack recipe");
        assertTrue(helper, BrewingHooks.isInput(helper.getLevel(), input),
                "NeoForge recipe input was rejected");
        assertTrue(helper, BrewingHooks.isIngredient(helper.getLevel(), ingredient),
                "NeoForge recipe ingredient was rejected");
        assertTrue(helper, BrewingHooks.hasMix(helper.getLevel(), input, ingredient),
                "NeoForge recipe was not detected");
        assertTrue(helper, BrewingHooks.mix(helper.getLevel(), ingredient, input).is(Items.NETHER_STAR),
                "NeoForge recipe output was not used");
        helper.succeed();
    }
    public static void potionBrewingApiUsesRecipeManager(GameTestHelper helper) {
        PotionBrewing brewing = helper.getLevel().potionBrewing();
        ItemStack apple = new ItemStack(Items.APPLE);
        ItemStack stick = new ItemStack(Items.STICK);

        assertTrue(helper, brewing.isInput(apple),
                "PotionBrewing rejected a datapack-only input");
        assertTrue(helper, brewing.isIngredient(stick),
                "PotionBrewing rejected a datapack-only ingredient");
        assertTrue(helper, brewing.hasMix(apple, stick),
                "PotionBrewing did not find a datapack-only recipe");
        assertTrue(helper, brewing.mix(stick, apple).is(Items.DIAMOND),
                "PotionBrewing did not assemble the datapack-only output");

        ItemStack splashAwkward = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.AWKWARD);
        assertTrue(helper, brewing.hasPotionMix(splashAwkward, new ItemStack(Items.MAGMA_CREAM)),
                "PotionBrewing.hasPotionMix did not use the datapack potion transformation");
        assertTrue(helper, brewing.isPotionIngredient(new ItemStack(Items.MAGMA_CREAM)),
                "PotionBrewing.isPotionIngredient did not use datapack recipes");
        assertTrue(helper, brewing.hasContainerMix(
                        PotionContents.createItemStack(Items.POTION, Potions.LUCK),
                        new ItemStack(Items.GUNPOWDER)),
                "PotionBrewing.hasContainerMix did not use the generic datapack conversion");
        assertTrue(helper, brewing.isContainerIngredient(new ItemStack(Items.GUNPOWDER)),
                "PotionBrewing.isContainerIngredient did not use datapack recipes");

        assertTrue(helper, brewing.getRecipes().stream()
                        .filter(RecipeManagerBrewingRecipe.class::isInstance)
                        .map(RecipeManagerBrewingRecipe.class::cast)
                        .anyMatch(recipe -> recipe.id().location().equals(CUSTOM_RECIPE)),
                "PotionBrewing.getRecipes did not expose the datapack recipe adapter");

        ItemStack bakedPotato = new ItemStack(Items.BAKED_POTATO);
        ItemStack bone = new ItemStack(Items.BONE);
        assertTrue(helper, brewing.hasMix(bakedPotato, bone),
                "PotionBrewing lost its NeoForge recipe fallback");
        assertTrue(helper, brewing.mix(bone, bakedPotato).is(Items.NETHER_STAR),
                "PotionBrewing did not assemble the NeoForge fallback recipe");
        helper.succeed();
    }
    public static void snapshotIsReused(GameTestHelper helper) {
        PotionBrewingAccess brewing = (PotionBrewingAccess) helper.getLevel().potionBrewing();
        BrewingRecipeSnapshot first = brewing.dynamicBrewing$getSnapshot(helper.getLevel());
        BrewingRecipeSnapshot second = brewing.dynamicBrewing$getSnapshot(helper.getLevel());

        assertTrue(helper, first == second, "Unchanged recipes rebuilt the brewing snapshot");
        assertValueEqual(helper, first.size(), 66, "indexed brewing recipe count");
        assertTrue(helper, first.find(
                        helper.getLevel(), new ItemStack(Items.APPLE), new ItemStack(Items.STICK))
                        .isPresent(),
                "Snapshot index did not find the datapack-only recipe");

        helper.succeed();
    }
    public static void brewsAwkwardPotionFromDatapack(GameTestHelper helper) {
        BrewingStandBlockEntity stand = populatedStand(helper,
                PotionContents.createItemStack(Items.POTION, Potions.WATER), new ItemStack(Items.NETHER_WART));
        assertRecipePresent(helper, stand.getItem(0), stand.getItem(3), "Water + Nether Wart");

        helper.succeedWhen(() -> {
            ItemStack result = stand.getItem(0);
            PotionContents contents = result.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            assertTrue(helper, result.is(Items.POTION), "Expected potion output, found " + result);
            assertTrue(helper, contents.is(Potions.AWKWARD),
                    "Expected minecraft:awkward, found potion contents " + contents);
            assertTrue(helper, stand.getItem(3).isEmpty(), "Nether Wart was not consumed");
        });
    }
    public static void missingRecipeDoesNotBrew(GameTestHelper helper) {
        ItemStack original = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        BrewingStandBlockEntity stand = populatedStand(helper, original.copy(), new ItemStack(Items.STICK));
        assertTrue(helper, BrewingHooks.find(helper.getLevel(), original, stand.getItem(3)).isEmpty(),
                "Test precondition failed: Water + Stick unexpectedly has a recipe");

        helper.runAfterDelay(40, () -> {
            assertTrue(helper, ItemStack.isSameItemSameComponents(original, stand.getItem(0)),
                    "Input changed without a recipe: " + stand.getItem(0));
            assertValueEqual(helper, stand.getItem(3).getCount(), 1, "unmatched catalyst count");
            helper.succeed();
        });
    }
    public static void executesCustomComponentOutputRecipe(GameTestHelper helper) {
        BrewingStandBlockEntity stand = populatedStand(helper,
                new ItemStack(Items.APPLE), new ItemStack(Items.STICK));
        assertRecipePresent(helper, stand.getItem(0), stand.getItem(3), "Apple + Stick");

        helper.succeedWhen(() -> {
            ItemStack result = stand.getItem(0);
            assertTrue(helper, result.is(Items.DIAMOND), "Expected custom Diamond output, found " + result);
            assertValueEqual(helper, result.get(DataComponents.CUSTOM_NAME),
                    Component.literal("Data-brewed Diamond"), "custom output name component");
            assertTrue(helper, stand.getItem(3).isEmpty(), "Stick catalyst was not consumed");
        });
    }

    private static BrewingStandBlockEntity populatedStand(GameTestHelper helper, ItemStack input,
                                                            ItemStack ingredient) {
        helper.setBlock(STAND_POS, Blocks.BREWING_STAND);
        BrewingStandBlockEntity stand = helper.getBlockEntity(STAND_POS, BrewingStandBlockEntity.class);
        assertTrue(helper, stand != null, "Brewing stand block entity was not created");
        stand.setItem(0, input);
        stand.setItem(3, ingredient);
        stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
        stand.setChanged();
        return stand;
    }

    private static void assertRecipePresent(GameTestHelper helper, ItemStack input, ItemStack ingredient,
                                             String description) {
        BrewingRecipeInput recipeInput = new BrewingRecipeInput(input, ingredient);
        var recipe = recipeManager(helper)
                .getRecipeFor(DynamicBrewing.BREWING_TYPE.get(), recipeInput, helper.getLevel());
        assertTrue(helper,
                recipe.isPresent(),
                description + " is absent from RecipeManager or did not match components");
    }

    private static void assertPotion(
            GameTestHelper helper,
            ItemStack stack,
            Item item,
            Holder<Potion> potion) {
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        assertTrue(helper, stack.is(item), "Expected " + item + ", found " + stack);
        assertTrue(helper, contents.is(potion), "Expected " + potion + ", found " + contents);
    }

    @SubscribeEvent
    public static void registerNeoForgeTestRecipe(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addRecipe(
                Ingredient.of(Items.BAKED_POTATO),
                Ingredient.of(Items.BONE),
                new ItemStack(Items.NETHER_STAR));
    }

    private static RecipeManager recipeManager(GameTestHelper helper) {
        return BrewingRecipeSnapshot.recipeManager(helper.getLevel());
    }

    @SuppressWarnings("unchecked")
    private static List<RecipeHolder<BrewingRecipe>> brewingRecipes(GameTestHelper helper) {
        return recipeManager(helper).getRecipes().stream()
                .filter(holder -> holder.value().getType() == DynamicBrewing.BREWING_TYPE.get())
                .map(holder -> (RecipeHolder<BrewingRecipe>) (RecipeHolder<?>) holder)
                .toList();
    }

    private static ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> recipeKey(ResourceLocation id) {
        return ResourceKey.create(Registries.RECIPE, id);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DynamicBrewing.MOD_ID, path);
    }

    private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        helper.assertTrue(condition, Component.literal(message));
    }

    private static <T> void assertValueEqual(GameTestHelper helper, T actual, T expected, String name) {
        helper.assertValueEqual(expected, actual, Component.literal(name));
    }
}
