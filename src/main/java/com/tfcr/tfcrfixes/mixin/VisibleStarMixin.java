package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cosmonautics 26.12.310 used to compute the sun's pixels before checking
 * which planets to draw. Do the same work on the render thread at the
 * first actual texture read instead. Deep space and custom skies share this path.
 */
@Pseudo
@Mixin(targets = "dev.devce.rocketnautics.client.DeepSpaceHandler", remap = false)
public abstract class VisibleStarMixin {
    @WrapWithCondition(method = "renderUniverse", at = @At(value = "INVOKE",
        target = "Ldev/devce/rocketnautics/client/SkyHandler;ensureStarPlasmaTexture()V"), require = 1)
    private static boolean tfcr$deferStar() {
        return false;
    }

    @Inject(method = "renderPlanet", at = @At(value = "FIELD", ordinal = 0,
        target = "Ldev/devce/rocketnautics/client/SkyHandler;STAR_PLASMA_TEXTURE_ID:Lnet/minecraft/resources/ResourceLocation;"),
        require = 1)
    private static void tfcr$starWillRender(CallbackInfoReturnable<Boolean> ci) {
        StarTextureInvoker.tfcr$prepareStar();
    }
}
