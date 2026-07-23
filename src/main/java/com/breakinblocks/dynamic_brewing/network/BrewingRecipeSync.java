package com.breakinblocks.dynamic_brewing.network;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class BrewingRecipeSync {
    private BrewingRecipeSync() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(
                BrewingRecipeSyncPayload.TYPE,
                BrewingRecipeSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientBrewingRecipeCache.replace(payload.recipes()));
    }

    public static void syncRecipes(OnDatapackSyncEvent event) {
        List<RecipeHolder<BrewingRecipe>> recipes = event.getPlayerList().getServer().getRecipeManager()
                .getRecipes().stream()
                .filter(holder -> holder.value().getType() == DynamicBrewing.BREWING_TYPE.get())
                .map(BrewingRecipeSync::castRecipe)
                .toList();
        BrewingRecipeSyncPayload payload = new BrewingRecipeSyncPayload(recipes);
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }

    @SuppressWarnings("unchecked")
    private static RecipeHolder<BrewingRecipe> castRecipe(RecipeHolder<?> holder) {
        return (RecipeHolder<BrewingRecipe>) holder;
    }
}
