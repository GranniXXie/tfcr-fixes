package com.tfcr.tfcrfixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cap repeat uploads for visible stars. VisibleStarMixin skips unused textures entirely. */
@Mixin(targets = "dev.devce.rocketnautics.client.SkyHandler", remap = false)
public abstract class StarPlasmaThrottleMixin {
    private static final long TFCR_FIXES$MIN_INTERVAL_MS = 5000L;
    private static long tfcr_fixes$lastAcceptedRun = Long.MIN_VALUE / 2;

    @Inject(method = "ensureStarPlasmaTexture", at = @At("HEAD"), cancellable = true)
    private static void tfcr_fixes$throttleStarPlasma(CallbackInfo ci) {
        long now = net.minecraft.Util.getMillis();
        if (now - tfcr_fixes$lastAcceptedRun < TFCR_FIXES$MIN_INTERVAL_MS) {
            ci.cancel();
        } else {
            tfcr_fixes$lastAcceptedRun = now;
        }
    }
}
