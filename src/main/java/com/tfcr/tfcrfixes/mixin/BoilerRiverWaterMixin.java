package com.tfcr.tfcrfixes.mixin;

import net.dries007.tfc.common.fluids.TFCFluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Create pump preserves TFC's river fluid, unlike an ordinary bucket.
 * Accept it only at the steam boiler. Keep fluid identity in every tank,
 * pipe and recipe. Salt and spring water must not qualify here.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.fluids.tank.BoilerData$BoilerFluidHandler", remap = false)
public abstract class BoilerRiverWaterMixin {
    @Inject(method = "isFluidValid(ILnet/neoforged/neoforge/fluids/FluidStack;)Z",
            at = @At("RETURN"), cancellable = true)
    private void tfcr$allowFreshRiverWater(int tank, FluidStack stack, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && !stack.isEmpty() && stack.getFluid() == TFCFluids.RIVER_WATER.get()) {
            result.setReturnValue(true);
        }
    }
}
