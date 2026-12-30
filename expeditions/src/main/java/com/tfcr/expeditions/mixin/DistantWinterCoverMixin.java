package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tfcr.expeditions.WinterCover;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.xuan.estfc.client.DistantSnowService", remap = false)
public abstract class DistantWinterCoverMixin {
    // This call only executes for a valid region sample and non-null, already adjusted temperature.
    @ModifyExpressionValue(method = "calcSnowDepthClient", at = @At(value = "INVOKE",
        target = "Lme/xuan/estfc/weather/SnowDepthRules;depthFromCoverage(FIF)I"))
    private static int tfcr$depth(int original, Level level, @Local Float temperature) {
        return WinterCover.distant(original, level, temperature);
    }
}
