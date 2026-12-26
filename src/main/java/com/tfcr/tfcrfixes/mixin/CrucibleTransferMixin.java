package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dries007.tfc.common.blockentities.CrucibleBlockEntity;
import net.dries007.tfc.common.fluids.FluidHelpers;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;

/** Keep TFC Alloy Extensions' fast pours without stranding a tail or creating metal. */
@Mixin(value = CrucibleBlockEntity.class, remap = false)
public abstract class CrucibleTransferMixin {
    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/common/fluids/FluidHelpers;transferExact(Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;I)Z"), require = 0)
    private static boolean tfcr$drainTail(IFluidHandler source, IFluidHandler crucible, int step,
                                          Operation<Boolean> original) {
        // serverTick already checked that the mold is molten. The accelerated
        // exact transfer simulates both endpoints and changes neither on failure.
        if (original.call(source, crucible, step)) return true;
        return step == 1 && FluidHelpers.transferExact(source, crucible, 1);
    }

    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/util/Helpers;mergeOutputFluidIntoSlot(Lnet/neoforged/neoforge/items/IItemHandlerModifiable;Lnet/neoforged/neoforge/fluids/FluidStack;FI)Lnet/neoforged/neoforge/fluids/FluidStack;"), require = 0)
    private static FluidStack tfcr$chargePartialFill(IItemHandlerModifiable slots, FluidStack offered,
                                                    float temperature, int slot, Operation<FluidStack> merge) {
        // TFC has already simulated this amount. Keep its fill and heat transfer.
        // The caller debits a full pour only when the returned remainder is empty.
        int amount = offered.getAmount();
        FluidStack left = merge.call(slots, offered, temperature, slot);
        if (!left.isEmpty() && left.getAmount() < amount && slot == CrucibleBlockEntity.SLOT_OUTPUT
            && slots instanceof CrucibleBlockEntity.CrucibleInventory tank) {
            tank.drain(amount - left.getAmount(), EXECUTE);
        }
        return left;
    }
}
