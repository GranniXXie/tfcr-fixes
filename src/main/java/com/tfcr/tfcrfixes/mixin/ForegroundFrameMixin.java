package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * With chunk workers queued on Windows the optional yield at the end of
 * runTick can give away several frame budgets after the FPS limiter ran.
 * Leave the actual FPS limiter, vsync, loading screens and unfocused windows alone.
 */
@Mixin(value = Minecraft.class, remap = false)
public abstract class ForegroundFrameMixin {
    @Unique private static final boolean tfcr$keepYield =
            Util.getPlatform() != Util.OS.WINDOWS || Boolean.getBoolean("tfcr.keepFrameYield");

    @WrapWithCondition(method = "runTick", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;yield()V"), require = 0)
    private boolean tfcr$yieldOutsideWorld() {
        if (tfcr$keepYield) return true;
        Minecraft client = (Minecraft) (Object) this;
        return client.level == null || client.screen != null || client.getOverlay() != null || !client.isWindowActive();
    }
}
