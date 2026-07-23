package com.breakinblocks.dynamic_brewing.network;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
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
        var recipes = event.getPlayerList().getServer().getRecipeManager()
                .getAllRecipesFor(DynamicBrewing.BREWING_TYPE.get());
        BrewingRecipeSyncPayload payload = new BrewingRecipeSyncPayload(recipes);
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }
}
