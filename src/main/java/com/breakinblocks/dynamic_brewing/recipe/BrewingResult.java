package com.breakinblocks.dynamic_brewing.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** Produces a brewing result from the matched container input. */
public sealed interface BrewingResult
        permits BrewingResult.StackOutput, BrewingResult.DynamicOutput {
    Codec<BrewingResult> CODEC = Codec.either(
                    DynamicOutput.CODEC,
                    ItemStackTemplate.CODEC)
            .xmap(
                    either -> either.map(result -> result, StackOutput::new),
                    result -> result instanceof StackOutput stack
                            ? Either.right(stack.template())
                            : Either.left((DynamicOutput) result));

    StreamCodec<RegistryFriendlyByteBuf, BrewingResult> STREAM_CODEC = StreamCodec.of(
            (buffer, result) -> {
                if (result instanceof StackOutput stack) {
                    buffer.writeByte(0);
                    ItemStackTemplate.STREAM_CODEC.encode(buffer, stack.template());
                } else if (result instanceof PotionOutput potion) {
                    buffer.writeByte(1);
                    Potion.STREAM_CODEC.encode(buffer, potion.potion());
                } else if (result instanceof ContainerOutput container) {
                    buffer.writeByte(2);
                    ItemStack.STREAM_CODEC.encode(buffer, new ItemStack(container.item()));
                } else {
                    throw new IllegalArgumentException("Unsupported brewing result: " + result);
                }
            },
            buffer -> switch (buffer.readUnsignedByte()) {
                case 0 -> new StackOutput(ItemStackTemplate.STREAM_CODEC.decode(buffer));
                case 1 -> new PotionOutput(Potion.STREAM_CODEC.decode(buffer));
                case 2 -> new ContainerOutput(ItemStack.STREAM_CODEC.decode(buffer).getItem());
                default -> throw new IllegalArgumentException("Unknown brewing result type in recipe payload");
            });

    ItemStack assemble(ItemStack input);

    ItemStack preview();

    default List<ItemStack> displayInputs(Ingredient input, HolderLookup.Provider registries) {
        ContextMap context = new ContextMap.Builder()
                .withParameter(SlotDisplayContext.REGISTRIES, registries)
                .create(SlotDisplayContext.CONTEXT);
        return input.display().resolveForStacks(context).stream()
                .filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
    }

    record StackOutput(ItemStackTemplate template) implements BrewingResult {
        public StackOutput(ItemStack stack) {
            this(ItemStackTemplate.fromNonEmptyStack(stack));
        }

        public ItemStack stack() {
            return template.create();
        }

        @Override
        public ItemStack assemble(ItemStack input) {
            return template.create();
        }

        @Override
        public ItemStack preview() {
            return template.create();
        }
    }

    sealed interface DynamicOutput extends BrewingResult permits PotionOutput, ContainerOutput {
        Codec<DynamicOutput> CODEC = OutputType.CODEC.dispatch(
                "type", DynamicOutput::type, OutputType::codec);

        OutputType type();
    }

    record PotionOutput(Holder<Potion> potion) implements DynamicOutput {
        private static final MapCodec<PotionOutput> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Potion.CODEC.fieldOf("potion").forGetter(PotionOutput::potion)
        ).apply(instance, PotionOutput::new));

        @Override
        public OutputType type() {
            return OutputType.POTION;
        }

        @Override
        public ItemStack assemble(ItemStack input) {
            return PotionContents.createItemStack(input.getItem(), potion);
        }

        @Override
        public ItemStack preview() {
            return PotionContents.createItemStack(Items.POTION, potion);
        }
    }

    record ContainerOutput(Item item) implements DynamicOutput {
        private static final MapCodec<ContainerOutput> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(ContainerOutput::item)
        ).apply(instance, ContainerOutput::new));

        @Override
        public OutputType type() {
            return OutputType.POTION_CONTAINER;
        }

        @Override
        public ItemStack assemble(ItemStack input) {
            return input.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                    .potion()
                    .map(potion -> PotionContents.createItemStack(item, potion))
                    .orElseGet(input::copy);
        }

        @Override
        public ItemStack preview() {
            return new ItemStack(item);
        }

        @Override
        public List<ItemStack> displayInputs(Ingredient input, HolderLookup.Provider registries) {
            List<Item> inputItems = input.items()
                    .map(Holder::value)
                    .distinct()
                    .toList();

            return registries.lookupOrThrow(Registries.POTION).listElements()
                    .flatMap(potion -> inputItems.stream()
                            .map(inputItem -> PotionContents.createItemStack(inputItem, potion)))
                    .toList();
        }
    }

    enum OutputType implements StringRepresentable {
        POTION("dynamic_brewing:potion", PotionOutput.CODEC),
        POTION_CONTAINER("dynamic_brewing:potion_container", ContainerOutput.CODEC);

        private static final Codec<OutputType> CODEC = StringRepresentable.fromEnum(OutputType::values);

        private final String serializedName;
        private final MapCodec<? extends DynamicOutput> codec;

        OutputType(String serializedName, MapCodec<? extends DynamicOutput> codec) {
            this.serializedName = serializedName;
            this.codec = codec;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        private MapCodec<? extends DynamicOutput> codec() {
            return codec;
        }
    }
}
