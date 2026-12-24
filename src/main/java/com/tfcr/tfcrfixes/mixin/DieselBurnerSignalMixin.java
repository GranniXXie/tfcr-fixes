package com.tfcr.tfcrfixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.jesz.createdieselgenerators.content.burner.BurnerBlockEntity", remap = false)
public abstract class DieselBurnerSignalMixin {
    // CDG 1.3.16: max(valve in [0,1], bestNeighborSignal * 4) drives BOTH heat
    // and fuel use. Even signal 1 made plant oil (strength .5) reach 2.5 heat.
    @ModifyArg(method = "tick()V", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"),
            index = 1, remap = false, allow = 1)
    private float tfcr_fixes$normalizeBurnerSignal(float scaledSignal) {
        return Math.clamp(scaledSignal / (15f * 4f), 0f, 1f);
    }
}
