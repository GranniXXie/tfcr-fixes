package com.tfcr.tfcrfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * OpenEndedPipe tests different fluids before it tests the waterlogged case.
 * A collision may otherwise replace the container itself, even in a fill probe.
 * Preserve ordinary source/flow interactions and water filling an empty host.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.fluids.OpenEndedPipe", remap = false)
public abstract class PipeOutletBlockMixin {
    @Shadow private Level world;
    @Shadow private BlockPos outputPos;

    @Inject(method = "provideFluidToSpace", cancellable = true, at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/fluids/FluidReactions;handlePipeSpillCollision(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/world/level/material/FluidState;)V"))
    private void tfcr$keepHost(FluidStack stack, boolean simulate, CallbackInfoReturnable<Boolean> cir) {
        var state = world.getBlockState(outputPos);
        if (state.hasBlockEntity() || state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            cir.setReturnValue(false);
        }
    }
}
