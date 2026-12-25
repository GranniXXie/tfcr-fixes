package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.tfcrfixes.ClimateMemo;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fog and sky sampling repeatedly evaluate the same solar curve. Only the terms that
 * depend on latitude and time are reusable. Nearby blocks can differ in climate or
 * altitude, especially around sea level. Always calculate the final temperature. */
@Mixin(value = OverworldClimateModel.class, remap = false)
public abstract class InstantTemperatureMemoMixin {
    @WrapOperation(method = "getInstantTemperature", at = @At(value = "INVOKE", target =
        "Lnet/dries007/tfc/util/climate/OverworldClimateModel;calculateDailyTemperature(JJI)F"))
    private float tfcr$daily(OverworldClimateModel model, long tick, long days, int z, Operation<Float> original) {
        var cache = ClimateMemo.forModel(model).daily(tick, days);
        float result = cache.get(z);
        if (Float.isNaN(result)) {
            result = original.call(model, tick, days, z);
            cache.put(z, result);
        }
        return result;
    }

    @WrapOperation(method = "getInstantTemperature", at = @At(value = "INVOKE", target =
        "Lnet/dries007/tfc/util/climate/OverworldClimateModel;calculateMonthlyTemperature(IF)F"))
    private float tfcr$monthly(OverworldClimateModel model, int z, float factor, Operation<Float> original) {
        var cache = ClimateMemo.forModel(model).monthly(factor);
        float result = cache.get(z);
        if (Float.isNaN(result)) {
            result = original.call(model, z, factor);
            cache.put(z, result);
        }
        return result;
    }
}
