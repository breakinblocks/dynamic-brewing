package com.breakinblocks.dynamic_brewing.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class BrewingRecipeSerializer implements RecipeSerializer<BrewingRecipe> {
    private static final MapCodec<BrewingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(BrewingRecipe::input),
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(BrewingRecipe::ingredient),
            BrewingResult.CODEC.fieldOf("result").forGetter(BrewingRecipe::result),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("steps").forGetter(BrewingRecipe::steps)
    ).apply(instance, BrewingRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, BrewingRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.input());
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.ingredient());
                BrewingResult.STREAM_CODEC.encode(buffer, recipe.result());
                buffer.writeBoolean(recipe.steps().isPresent());
                recipe.steps().ifPresent(buffer::writeVarInt);
            },
            buffer -> new BrewingRecipe(
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    Ingredient.CONTENTS_STREAM_CODEC.decode(buffer),
                    BrewingResult.STREAM_CODEC.decode(buffer),
                    buffer.readBoolean() ? Optional.of(buffer.readVarInt()) : Optional.empty()
            )
    );

    @Override
    public MapCodec<BrewingRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, BrewingRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
