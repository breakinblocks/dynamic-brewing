package com.breakinblocks.dynamic_brewing.mixin;

import com.breakinblocks.dynamic_brewing.RecipeManagerRevisionAccess;
import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin implements RecipeManagerRevisionAccess {
    @Unique
    private volatile long dynamicBrewing$revision;

    @Override
    public long dynamicBrewing$getRevision() {
        return dynamicBrewing$revision;
    }

    @Inject(
            method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
                    + "Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("RETURN"))
    private void dynamicBrewing$recipesApplied(
            Map<ResourceLocation, JsonElement> recipes,
            ResourceManager resourceManager,
            ProfilerFiller profiler,
            CallbackInfo ci) {
        dynamicBrewing$revision++;
    }

    @Inject(method = "replaceRecipes", at = @At("RETURN"))
    private void dynamicBrewing$recipesReplaced(Iterable<?> recipes, CallbackInfo ci) {
        dynamicBrewing$revision++;
    }
}
