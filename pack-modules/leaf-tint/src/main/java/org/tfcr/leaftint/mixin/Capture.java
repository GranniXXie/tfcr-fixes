package org.tfcr.leaftint.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.model.bakery.SoftwareModelTextureBakery", priority = 1100, remap = false)
abstract class Capture {
    // Capture the CPU tint in this invocation only, before VoxyCompact asks for biome lookup.
    @ModifyExpressionValue(method = "bakeBlockModel", at = @At(value = "INVOKE",
        target = "Lnet/rasanovum/roxy/bridge/RoxyModelTintBridge;metadata(Ljava/lang/Object;Ljava/lang/Object;I)I"), require = 0)
    private int tfcr$capture(int value,
            @Share(value = "leaf", namespace = "tfcr_leaf_tint") LocalIntRef baked) {
        baked.set(value);
        return value;
    }
}
