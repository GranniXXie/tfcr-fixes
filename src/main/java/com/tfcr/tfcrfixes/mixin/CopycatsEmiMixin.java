package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.client.CopycatsVisibility;
import dev.emi.emi.api.EmiRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Copycats+ 3.0.11 retains a registry and mutates it on the render thread during EMI's bake. */
@Pseudo
@Mixin(targets = "com.copycatsplus.copycats.compat.recipe_viewers.CopycatsEMI", remap = false)
public abstract class CopycatsEmiMixin {
    @Inject(method = "register", at = @At("RETURN"))
    private void tfcr$registerVisibility(EmiRegistry registry, CallbackInfo callback) {
        CopycatsVisibility.register(registry);
    }

    @Inject(method = "refreshItemList", at = @At("HEAD"), cancellable = true)
    private static void tfcr$refreshVisibility(CallbackInfo callback) {
        CopycatsVisibility.refresh();
        callback.cancel();
    }
}
