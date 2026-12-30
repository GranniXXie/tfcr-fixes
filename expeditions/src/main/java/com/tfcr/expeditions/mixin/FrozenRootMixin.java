package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.tfcr.expeditions.IceAge;
import net.dries007.tfc.common.blocks.plant.Plant;
import net.dries007.tfc.common.blocks.plant.TallWaterPlantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TallWaterPlantBlock.class, remap = false)
public abstract class FrozenRootMixin {
    // TFC has already found a viable spread site. Keep all other water plants
    // and direct placement intact, including a parent's last harvest.
    @WrapWithCondition(method = "spread", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/common/blocks/plant/TallWaterPlantBlock;placeTwoHalves(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;ILnet/minecraft/util/RandomSource;)V"))
    private boolean tfcr$allowRootSpread(TallWaterPlantBlock plant, LevelAccessor level,
            BlockPos pos, int flags, RandomSource random) {
        var species = plant.getPlant();
        return (species != Plant.CATTAIL && species != Plant.WATER_TARO) || !IceAge.sealed(level);
    }
}
