package com.breakinblocks.dynamic_brewing;

import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import java.util.List;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

/** Uses NeoForge's selective recipe synchronization for client brewing and recipe viewers. */
@EventBusSubscriber(modid = DynamicBrewing.MOD_ID)
public final class BrewingRecipeSync {
    private BrewingRecipeSync() {}

    @SubscribeEvent
    public static void requestSync(OnDatapackSyncEvent event) {
        event.sendRecipes(DynamicBrewing.BREWING_TYPE.get());
    }

    @EventBusSubscriber(modid = DynamicBrewing.MOD_ID, value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static final class Client {
        private Client() {}

        @SubscribeEvent
        public static void receive(net.neoforged.neoforge.client.event.RecipesReceivedEvent event) {
            if (event.getRecipeTypes().contains(DynamicBrewing.BREWING_TYPE.get())) {
                List<net.minecraft.world.item.crafting.RecipeHolder<BrewingRecipe>> recipes =
                        List.copyOf(event.getRecipeMap().byType(DynamicBrewing.BREWING_TYPE.get()));
                ClientBrewingRecipes.replace(recipes);
            }
        }
    }
}
