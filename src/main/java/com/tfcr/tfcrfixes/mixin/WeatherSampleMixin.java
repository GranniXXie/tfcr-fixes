package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ESTFC samples one remembered biome position per weather step. A full ticket
 * can exist before terrain is ready. Use the existing unloaded-position branch
 * for that step, before both the snow seed and the subsequent climate queries.
 */
@Pseudo
@Mixin(targets = "me.xuan.estfc.weather.WeatherCycleService", remap = false)
public abstract class WeatherSampleMixin {
    @Unique
    private static final boolean tfcr$checkWeatherSamples = !Boolean.getBoolean("tfcr.stockWeatherSample")
            && ModList.get().getModContainerById("estfc")
                    .filter(mod -> "0.1.6-beta".equals(mod.getModInfo().getVersion().toString()))
                    .isPresent();

    @WrapOperation(method = "tickWeatherCycle(Lnet/minecraft/server/level/ServerLevel;)V",
            at = @At(value = "INVOKE", target =
                "Lnet/minecraft/server/level/ServerLevel;isLoaded(Lnet/minecraft/core/BlockPos;)Z"), require = 0)
    private static boolean tfcr$weatherSampleReady(ServerLevel level, BlockPos pos, Operation<Boolean> loaded) {
        if (!loaded.call(level, pos)) return false;
        if (!tfcr$checkWeatherSamples || !level.getServer().isSameThread()) return true;
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }
}
