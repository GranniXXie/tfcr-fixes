package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.expeditions.IceAge;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = OverworldClimateModel.class, remap = false)
public abstract class GlacialTemperatureMixin {
    // Before TFCR's tick cache stores the result. Never apply it twice on a cache hit.
    @ModifyExpressionValue(method = "getInstantTemperature", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/util/climate/OverworldClimateModel;adjustTemperatureByElevation(IFFF)F"))
    private float tfcr$surface(float raw, LevelReader level, BlockPos pos, long time, int monthDays) {
        return IceAge.reduce(raw, level, pos.getY(), time);
    }
}
