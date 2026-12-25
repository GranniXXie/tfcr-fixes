package com.tfcr.tfcrfixes.mixin;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sable 2.0.7 still ticks the heat map of a retired plot. No block move can be
 * valid once the parent body is gone, including later pieces of the same split. */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.plot.heat.SubLevelHeatMapManager", remap = false)
public abstract class RetiredPlotMixin {
    @Shadow @Final private ServerSubLevel subLevel;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tfcr$skipRetiredParent(CallbackInfo ci) {
        if (subLevel.isRemoved()) ci.cancel();
    }

    @Inject(method = "split", at = @At(value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/SubLevelAssemblyHelper;assembleBlocks(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/lang/Iterable;Ldev/ryanhcode/sable/companion/math/BoundingBox3ic;)Ldev/ryanhcode/sable/sublevel/ServerSubLevel;"),
            cancellable = true)
    private void tfcr$stopAfterRetirement(CallbackInfo ci) {
        if (subLevel.isRemoved()) ci.cancel();
    }
}
