package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.DeckCropClimate;
import net.dries007.tfc.util.tracker.WeatherHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Level.isRainingAt still checks sky access on the actual deck. Only the local TFC
 * rain/snow decision uses the physical position of an exposed crop column. */
@Mixin(value = WeatherHelpers.class, remap = false)
public abstract class DeckCropPrecipitationMixin {
    @ModifyVariable(method = "getPrecipitationAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/biome/Biome$Precipitation;)Lnet/minecraft/world/level/biome/Biome$Precipitation;",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1, allow = 1)
    private static BlockPos tfcr$deckWeather(BlockPos pos, Level level, BlockPos original, Biome.Precipitation fallback) {
        return DeckCropClimate.position(level, pos, DeckCropClimate.Sample.PRECIPITATION);
    }
}
