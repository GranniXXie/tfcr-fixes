package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.tfcrfixes.CablecarRetries;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A future TickTask timestamp is not a minimum start time. While the server has
 * budget it will poll the same deferred restoration again in the very same tick.
 * Retain the original queue, shutdown check, retry counter and action, and leave
 * player assembly, anchors, persistence and the initial join hooks untouched.
 */
@Pseudo
@Mixin(targets = "net.cablecars.aeronautics.GondolaConstraintManager", remap = false)
public abstract class CablecarRetryMixin {
    @WrapOperation(method = {
            "restoreGondolas(Lnet/minecraft/server/level/ServerLevel;I)V",
            "reconcileWorldJoinPopulation(Lnet/minecraft/server/level/ServerLevel;)V"
        }, at = @At(value = "INVOKE", target =
            "Lnet/cablecars/aeronautics/GondolaConstraintManager;schedule(Lnet/minecraft/server/level/ServerLevel;ILjava/lang/Runnable;)V"))
    private static void tfcr$waitForLevelTime(ServerLevel level, int delay, Runnable task, Operation<Void> schedule) {
        if (delay <= 0 || !level.getServer().isSameThread() || Boolean.getBoolean("tfcr.stockCablecarRetries")) {
            schedule.call(level, delay, task);
            return;
        }
        CablecarRetries.after(level, delay, () -> schedule.call(level, 0, task));
    }
}
