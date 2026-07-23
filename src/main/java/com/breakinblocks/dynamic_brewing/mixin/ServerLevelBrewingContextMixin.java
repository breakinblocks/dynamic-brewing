package com.breakinblocks.dynamic_brewing.mixin;

import com.breakinblocks.dynamic_brewing.BrewingContext;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class ServerLevelBrewingContextMixin {
    @Inject(method = "potionBrewing", at = @At("RETURN"))
    private void dynamicBrewing$rememberBrewingLevel(CallbackInfoReturnable<PotionBrewing> cir) {
        BrewingContext.register(cir.getReturnValue(), (ServerLevel) (Object) this);
    }
}
