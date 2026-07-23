package com.breakinblocks.dynamic_brewing;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(DynamicBrewing.MOD_ID)
public final class DynamicBrewing {
    public static final String MOD_ID = "dynamic_brewing";

    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<BrewingRecipe>> BREWING_TYPE =
            RECIPE_TYPES.register("brewing", () -> RecipeType.simple(BrewingRecipe.ID));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BrewingRecipe>> BREWING_SERIALIZER =
            RECIPE_SERIALIZERS.register("brewing", () -> BrewingRecipeSerializer.INSTANCE);

    public DynamicBrewing(IEventBus modBus) {
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        registerGameTestsWhenPresent(modBus);
    }

    private static void registerGameTestsWhenPresent(IEventBus modBus) {
        try {
            modBus.register(Class.forName(
                    "com.breakinblocks.dynamic_brewing.gametest.BrewingGameTestRegistration"));
        } catch (ClassNotFoundException ignored) {
            // The game-test source set is intentionally absent from production jars.
        }
    }
}
