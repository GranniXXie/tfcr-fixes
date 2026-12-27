package com.tfcr.expeditions.mixin;

import com.tfcr.expeditions.IceAge;
import net.dries007.tfc.common.blocks.plant.fruit.GrowingFruitTreeBranchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GrowingFruitTreeBranchBlock.class, remap = false)
public abstract class FrozenBranchMixin {
    @Inject(method = "grow", at = @At("HEAD"), cancellable = true)
    private void tfcr$stopBranches(BlockState state, ServerLevel level, BlockPos pos,
            RandomSource random, int steps, CallbackInfo ci) {
        if (IceAge.sealed(level)) ci.cancel();
    }
}
