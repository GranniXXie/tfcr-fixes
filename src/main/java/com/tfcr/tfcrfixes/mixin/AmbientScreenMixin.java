package com.tfcr.tfcrfixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Ambience Mini 2.7.10 switches on the canonical name, which is null for anonymous
 * mod screens. Classify only those by the nearest named parent. */
@Pseudo
@Mixin(targets = "me.molybdenum.ambience_mini.engine.client.core.state.BaseScreenState", remap = false)
public abstract class AmbientScreenMixin {
    @ModifyVariable(method = "handleScreenChanged", at = @At("HEAD"), argsOnly = true, require = 0)
    private Class<?> tfcr$namedScreen(Class<?> screen) {
        while (screen != null && screen.getCanonicalName() == null) screen = screen.getSuperclass();
        return screen;
    }
}
