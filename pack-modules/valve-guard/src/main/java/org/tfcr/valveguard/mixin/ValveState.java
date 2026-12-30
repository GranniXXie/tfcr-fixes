package org.tfcr.valveguard.mixin;

import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity$ValvePipeBehaviour", remap = false)
abstract class ValveState {
    // Propagation obtains the neighbour state and behaviour separately. A stale valve
    // cannot route fluid through a replacement. Leave valid valves and their axes to Create.
    @Inject(method = "canHaveFlowToward(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void tfcr$checkValve(BlockState state, Direction side, CallbackInfoReturnable<Boolean> result) {
        if (!(state.getBlock() instanceof FluidValveBlock)) result.setReturnValue(false);
    }
}
