package com.breakinblocks.dynamic_brewing.mixin.client;

import com.breakinblocks.dynamic_brewing.BrewingContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
abstract class ClientLevelBrewingContextMixin {
    @Inject(method = "potionBrewing", at = @At("RETURN"))
    private void dynamicBrewing$rememberBrewingLevel(CallbackInfoReturnable<PotionBrewing> cir) {
        BrewingContext.register(cir.getReturnValue(), (ClientLevel) (Object) this);
    }
}
