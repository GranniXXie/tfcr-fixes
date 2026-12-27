package com.tfcr.expeditions.mixin;

import com.tfcr.expeditions.IceAge;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// TFC saplings also call advanceTree once their individual timers expire.
@Mixin(SaplingBlock.class)
public abstract class FrozenSaplingMixin {
    @Inject(method = "advanceTree", at = @At("HEAD"), cancellable = true)
    private void tfcr$stopTree(ServerLevel level, BlockPos pos, BlockState state,
            RandomSource random, CallbackInfo ci) {
        if (IceAge.sealed(level)) ci.cancel();
    }
}
