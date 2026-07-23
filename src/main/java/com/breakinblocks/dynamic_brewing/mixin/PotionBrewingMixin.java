package com.breakinblocks.dynamic_brewing.mixin;

import com.breakinblocks.dynamic_brewing.BrewingContext;
import com.breakinblocks.dynamic_brewing.BrewingHooks;
import com.breakinblocks.dynamic_brewing.PotionBrewingAccess;
import com.breakinblocks.dynamic_brewing.recipe.BrewingRecipeSnapshot;
import java.lang.ref.WeakReference;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.brewing.BrewingRecipeRegistry;
import net.neoforged.neoforge.common.brewing.IBrewingRecipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.jetbrains.annotations.Nullable;

@Mixin(PotionBrewing.class)
abstract class PotionBrewingMixin implements PotionBrewingAccess {
    @Shadow
    @Final
    private BrewingRecipeRegistry registry;

    @Unique
    private WeakReference<Level> dynamicBrewing$level = new WeakReference<>(null);

    @Unique
    @Nullable
    private volatile BrewingRecipeSnapshot dynamicBrewing$snapshot;

    @Override
    public List<IBrewingRecipe> dynamicBrewing$getNeoForgeRecipes() {
        return registry.recipes();
    }

    @Override
    public void dynamicBrewing$setLevel(Level level) {
        dynamicBrewing$level = new WeakReference<>(level);
    }

    @Override
    public Level dynamicBrewing$getLevel() {
        return dynamicBrewing$level.get();
    }

    @Override
    public BrewingRecipeSnapshot dynamicBrewing$getSnapshot(Level level) {
        BrewingRecipeSnapshot snapshot = dynamicBrewing$snapshot;
        if (snapshot == null || !snapshot.isCurrent(level)) {
            snapshot = level.recipeAccess() instanceof net.minecraft.world.item.crafting.RecipeManager
                    ? BrewingRecipeSnapshot.create(level, registry.recipes())
                    : BrewingRecipeSnapshot.create(level);
            dynamicBrewing$snapshot = snapshot;
        }
        return snapshot;
    }

    @Inject(method = "isIngredient", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$isIngredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.isIngredient(level, stack));
        }
    }

    @Inject(method = "isInput", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$isInput(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.isInput(level, stack));
        }
    }

    @Inject(method = "isContainerIngredient", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$isContainerIngredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.isContainerIngredient(level, stack));
        }
    }

    @Inject(method = "isPotionIngredient", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$isPotionIngredient(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.isPotionIngredient(level, stack));
        }
    }

    @Inject(method = "hasMix", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$hasMix(
            ItemStack input, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.hasMix(level, input, ingredient));
        }
    }

    @Inject(method = "hasContainerMix", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$hasContainerMix(
            ItemStack input, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.hasContainerMix(level, input, ingredient));
        }
    }

    @Inject(method = "hasPotionMix", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$hasPotionMix(
            ItemStack input, ItemStack ingredient, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.hasPotionMix(level, input, ingredient));
        }
    }

    @Inject(method = "mix", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$mix(
            ItemStack ingredient, ItemStack input, CallbackInfoReturnable<ItemStack> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.mix(level, ingredient, input));
        }
    }

    @Inject(method = "isBrewablePotion", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$isBrewablePotion(
            Holder<Potion> potion, CallbackInfoReturnable<Boolean> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(BrewingHooks.isBrewablePotion(level, potion));
        }
    }

    @Inject(method = "getRecipes", at = @At("HEAD"), cancellable = true)
    private void dynamicBrewing$getRecipes(CallbackInfoReturnable<List<IBrewingRecipe>> cir) {
        Level level = dynamicBrewing$level();
        if (level != null) {
            cir.setReturnValue(dynamicBrewing$getSnapshot(level).allRecipes());
        }
    }

    private Level dynamicBrewing$level() {
        return BrewingContext.find((PotionBrewing) (Object) this);
    }
}
