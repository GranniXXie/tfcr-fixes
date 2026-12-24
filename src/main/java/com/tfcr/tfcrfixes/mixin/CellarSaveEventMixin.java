package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.CellarFlush;
import com.yukimods.firmalifehardcore.event.CellarEventHandler;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Avoid a duplicate snapshot only when this exact level was prepared before the save. */
@Mixin(value = CellarEventHandler.class, remap = false)
public abstract class CellarSaveEventMixin {
    @Inject(method = "onLevelSave", at = @At("HEAD"), cancellable = true)
    private static void tfcr$skipSecondSnapshot(LevelEvent.Save event, CallbackInfo ci) {
        if (event.getLevel() instanceof CellarFlush prepared && prepared.tfcr$preparedRooms()) ci.cancel();
    }
}
