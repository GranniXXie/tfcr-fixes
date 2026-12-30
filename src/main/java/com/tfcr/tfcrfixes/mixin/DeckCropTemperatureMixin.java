package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.DeckCropClimate;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Leave Climate's original arguments available to Firmalife Hardcore's cellar lookup.
 * The crop growth callback uses an explicit time, while the current read uses the calendar. */
@Mixin(value = Climate.class, remap = false)
public abstract class DeckCropTemperatureMixin {
    @ModifyArg(method = {
            "getInstantTemperature(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/dries007/tfc/util/calendar/ICalendar;J)F",
            "getInstantTemperature(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/dries007/tfc/util/calendar/ICalendar;)F"
    }, at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/climate/ClimateModel;getInstantTemperature("
            + "Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;JI)F"),
            index = 1, require = 2, allow = 2)
    private static BlockPos tfcr$deckTemperature(LevelReader reader, BlockPos pos, long tick, int days) {
        return DeckCropClimate.position(reader, pos, DeckCropClimate.Sample.CROP);
    }
}
