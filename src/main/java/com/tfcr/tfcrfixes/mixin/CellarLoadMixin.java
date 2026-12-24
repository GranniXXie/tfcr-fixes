package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.yukimods.firmalifehardcore.util.CellarSpace;
import com.yukimods.firmalifehardcore.util.CellarTracker;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** HardCore restores resistance and canopy ratio before this call. An eager
 * getBlockState for each wall would load distant chunks during world startup.
 * Keep the stored readings until the normal loaded-room check can run. */
@Mixin(value = CellarTracker.class, remap = false)
public abstract class CellarLoadMixin {
    @WrapWithCondition(method = "load", at = @At(value = "INVOKE",
            target = "Lcom/yukimods/firmalifehardcore/util/CellarDetector;calculateThermal(Lnet/minecraft/world/level/Level;Lcom/yukimods/firmalifehardcore/util/CellarSpace;)V"))
    private boolean tfcr$loadedWallsOnly(Level level, CellarSpace space) {
        for (var wall : space.wallPositions) if (!level.isLoaded(wall)) return false;
        return true;
    }
}
