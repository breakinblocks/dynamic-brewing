package com.breakinblocks.dynamic_brewing.network;

import com.breakinblocks.dynamic_brewing.DynamicBrewing;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipe;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeSerializer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

public record BrewingRecipeSyncPayload(List<RecipeHolder<BrewingRecipe>> recipes) implements CustomPacketPayload {
    public static final Type<BrewingRecipeSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(DynamicBrewing.MOD_ID, "brewing_recipes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BrewingRecipeSyncPayload> STREAM_CODEC = StreamCodec.of(
            BrewingRecipeSyncPayload::encode,
            BrewingRecipeSyncPayload::decode);

    public BrewingRecipeSyncPayload {
        recipes = List.copyOf(recipes);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private static void encode(RegistryFriendlyByteBuf buffer, BrewingRecipeSyncPayload payload) {
        buffer.writeVarInt(payload.recipes.size());
        for (RecipeHolder<BrewingRecipe> holder : payload.recipes) {
            ResourceLocation.STREAM_CODEC.encode(buffer, holder.id().location());
            BrewingRecipeSerializer.STREAM_CODEC.encode(buffer, holder.value());
        }
    }

    private static BrewingRecipeSyncPayload decode(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        List<RecipeHolder<BrewingRecipe>> recipes = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> id =
                    ResourceKey.create(Registries.RECIPE, ResourceLocation.STREAM_CODEC.decode(buffer));
            recipes.add(new RecipeHolder<>(id, BrewingRecipeSerializer.STREAM_CODEC.decode(buffer)));
        }
        return new BrewingRecipeSyncPayload(recipes);
    }
}
