package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.SnowThermalMelt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.21.1: only reached after SnowLayerBlock's own block-light > 11 check. */
@Mixin(value = SnowLayerBlock.class, remap = false)
public abstract class SnowThermalMeltMixin {
    @Inject(method = "randomTick(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/SnowLayerBlock;"
                    + "dropResources(Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"),
            cancellable = true, require = 1, allow = 1)
    private void tfcr$thermalMelt(BlockState state, ServerLevel level, BlockPos pos, RandomSource random,
                                  CallbackInfo ci) {
        if (SnowThermalMelt.handle(level, pos, state)) ci.cancel();
    }
}
