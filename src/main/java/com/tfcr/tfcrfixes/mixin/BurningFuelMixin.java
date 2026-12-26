package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.FLTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.tfcrfixes.BurningFuel;
import net.dries007.tfc.common.blockentities.AbstractFirepitBlockEntity;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.util.data.Fuel;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AbstractFirepitBlockEntity.class, remap = false)
abstract class BurningFuelMixin implements BurningFuel {
    @Shadow protected int burnTicks;
    @Unique private boolean tfcr$tainted;
    @Unique private static final String tfcr$KEY = "tfcr_bad_smoke";

    @Override public boolean tfcr$poorSmoke() {
        return burnTicks > 0 && tfcr$tainted;
    }

    // TFC takes the actual fuel out of slot zero as soon as it lights.
    @WrapOperation(method = "consumeFuel", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/util/data/Fuel;get(Lnet/minecraft/world/item/ItemStack;)Lnet/dries007/tfc/util/data/Fuel;"))
    private Fuel tfcr$remember(ItemStack stack, Operation<Fuel> lookup) {
        Fuel fuel = lookup.call(stack);
        if (fuel != null) tfcr$tainted = !stack.is(FLTags.Items.SMOKING_FUEL);
        return fuel;
    }

    // Catch-up may skip several fuels. Only a removed unit still burning at
    // the end of the interval matters. Leave all fuel calculations to TFC.
    @WrapOperation(method = "onCalendarUpdate", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/common/component/heat/HeatCapability;consumeFuelForTicks(JLnet/neoforged/neoforge/items/IItemHandlerModifiable;IFII)Lnet/dries007/tfc/common/component/heat/HeatCapability$Remainder;"))
    private HeatCapability.Remainder tfcr$advance(long ticks, IItemHandlerModifiable slots, int clock,
            float temp, int first, int last, Operation<HeatCapability.Remainder> run) {
        int occupied = 0, unsuitable = 0;
        if (ticks >= clock) {
            for (int i = first; i <= last; i++) {
                ItemStack unit = slots.getStackInSlot(i);
                if (unit.isEmpty()) continue;
                occupied |= 1 << i;
                if (!unit.is(FLTags.Items.SMOKING_FUEL)) unsuitable |= 1 << i;
            }
        }
        HeatCapability.Remainder result = run.call(ticks, slots, clock, temp, first, last);
        if (result.burnTicks() > 0 && occupied != 0) {
            for (int i = last; i >= first; i--) {
                if ((occupied & 1 << i) != 0 && slots.getStackInSlot(i).isEmpty()) {
                    tfcr$tainted = (unsuitable & 1 << i) != 0;
                    break;
                }
            }
        }
        return result;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void tfcr$save(CompoundTag data, HolderLookup.Provider lookup, CallbackInfo ci) {
        if (tfcr$poorSmoke()) data.putBoolean(tfcr$KEY, true);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void tfcr$restore(CompoundTag data, HolderLookup.Provider lookup, CallbackInfo ci) {
        tfcr$tainted = data.getBoolean(tfcr$KEY);
    }

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void tfcr$convert(AbstractFirepitBlockEntity<?> from, CallbackInfo ci) {
        tfcr$tainted = from instanceof BurningFuel fuel && fuel.tfcr$poorSmoke();
    }
}
