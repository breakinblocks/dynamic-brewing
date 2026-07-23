package com.breakinblocks.dynamic_brewing.gametest;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.BlockBasedTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class BrewingGameTestRegistration {
    private static final Identifier STRUCTURE =
            Identifier.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "empty");

    private BrewingGameTestRegistration() {}

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "brewing"),
                new TestEnvironmentDefinition.AllOf(List.of()));

        register(event, environment, "recipe_manager_contains_brewing_recipes", 20,
                BrewingGameTests::recipeManagerContainsBrewingRecipes);
        register(event, environment, "steps_use_shortest_path", 20,
                BrewingGameTests::stepsUseShortestPathRegardlessOfRecipeOrder);
        register(event, environment, "supports_potion_containers", 20,
                BrewingGameTests::supportsEveryPotionContainerAndGenericConversions);
        register(event, environment, "neoforge_fallback", 20,
                BrewingGameTests::fallsBackToNeoForgeBrewingRecipes);
        register(event, environment, "potion_brewing_api", 20,
                BrewingGameTests::potionBrewingApiUsesRecipeManager);
        register(event, environment, "snapshot_reuse", 20,
                BrewingGameTests::snapshotIsReused);
        register(event, environment, "brew_awkward", 450,
                BrewingGameTests::brewsAwkwardPotionFromDatapack);
        register(event, environment, "missing_recipe", 80,
                BrewingGameTests::missingRecipeDoesNotBrew);
        register(event, environment, "custom_component_output", 450,
                BrewingGameTests::executesCustomComponentOutputRecipe);
    }

    private static void register(
            RegisterGameTestsEvent event,
            Holder<TestEnvironmentDefinition<?>> environment,
            String name,
            int timeout,
            Consumer<GameTestHelper> function) {
        TestData<Holder<TestEnvironmentDefinition<?>>> data =
                new TestData<>(environment, STRUCTURE, timeout, 0, true);
        event.registerTest(
                Identifier.fromNamespaceAndPath(DynamicBrewing.MOD_ID, name),
                new DirectTest(data, function));
    }

    private static final class DirectTest extends GameTestInstance {
        private final Consumer<GameTestHelper> function;

        private DirectTest(
                TestData<Holder<TestEnvironmentDefinition<?>>> data,
                Consumer<GameTestHelper> function) {
            super(data);
            this.function = function;
        }

        @Override
        public void run(GameTestHelper helper) {
            function.accept(helper);
        }

        @Override
        public MapCodec<? extends GameTestInstance> codec() {
            return BlockBasedTestInstance.CODEC;
        }

        @Override
        protected MutableComponent typeDescription() {
            return Component.literal("Dynamic Brewing");
        }
    }
}
