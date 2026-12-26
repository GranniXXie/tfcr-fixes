package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * JourneyMap can stringify a render type while sampling a sprite on JM-task-*.
 * Avoid asking Veil for GPU capabilities just to describe the shader from there.
 * Only toString uses the fallback label. Neither shader selection nor drawing changes.
 */
@Pseudo
@Mixin(targets = "dev.eriksonn.aeronautics.index.client.AeroRenderTypes$LevititeShaderState", remap = false)
public abstract class LevititeDescriptionMixin {
    @WrapOperation(method = "toString()Ljava/lang/String;", at = @At(value = "INVOKE", target =
        "Ldev/eriksonn/aeronautics/content/blocks/levitite/LevititeShaderManager;isEnabled()Z"))
    private boolean tfcr$describeOnWorker(Operation<Boolean> enabled) {
        return RenderSystem.isOnRenderThread() && enabled.call();
    }
}
