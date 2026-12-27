package com.tfcr.expeditions.mixin;

import com.tfcr.expeditions.IceAge;
import net.dries007.tfc.common.blocks.plant.fruit.BananaPlantBlock;
import net.dries007.tfc.common.blocks.plant.fruit.StationaryBerryBushBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Spreading bushes and canes inherit this tick. It drives both fruiting and spread.
@Mixin(value = {StationaryBerryBushBlock.class, BananaPlantBlock.class}, remap = false)
public abstract class FrozenBushMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void tfcr$stopFruit(BlockState state, ServerLevel level, BlockPos pos,
            RandomSource random, CallbackInfo ci) {
        if (IceAge.sealed(level)) ci.cancel();
    }
}
