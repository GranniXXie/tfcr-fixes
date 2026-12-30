package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.DeckCropClimate;
import net.dries007.tfc.common.blocks.soil.FarmlandBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = FarmlandBlock.class, remap = false)
public abstract class DeckFarmlandRainMixin {
    @ModifyArg(method = "getInstantRainHydration(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;J)I",
            at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/climate/ClimateModel;getInstantRainfall("
                    + "Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;JI)F"),
            index = 1, require = 1, allow = 1)
    private static BlockPos tfcr$deckRain(LevelReader reader, BlockPos pos, long tick, int days) {
        return DeckCropClimate.position(reader, pos, DeckCropClimate.Sample.SOIL);
    }
}
