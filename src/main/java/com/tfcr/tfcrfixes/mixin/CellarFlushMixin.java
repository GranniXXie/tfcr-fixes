package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.CellarFlush;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In 1.21.1 LevelEvent.Save comes AFTER DimensionDataStorage.save(). */
@Mixin(value = ServerLevel.class, remap = false)
public abstract class CellarFlushMixin implements CellarFlush {
    @Unique private boolean tfcr$roomsPrepared;

    @Inject(method = "saveLevelData", at = @At("HEAD"), require = 0)
    private void tfcr$prepareRooms(CallbackInfo ci) {
        tfcr$roomsPrepared = false;
        if (ModList.get().isLoaded("firmalifehardcore")) {
            tfcr$roomsPrepared = CellarFlush.prepare((ServerLevel) (Object) this);
        }
    }

    @Override public boolean tfcr$preparedRooms() {
        return tfcr$roomsPrepared;
    }

    @Inject(method = "save", at = @At("RETURN"), require = 0)
    private void tfcr$finishedSaving(CallbackInfo ci) {
        tfcr$roomsPrepared = false;
    }
}
