package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.tfcr.tfcrfixes.PortableFuel;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Keep AD's one-bucket debit, cutoff, speed update and configured multipliers intact. */
@Pseudo
@Mixin(targets = "com.aeronauticaldiesel.content.FuelTankBlockEntity", remap = false)
public abstract class AircraftTankFeedMixin {
    @Shadow public abstract FluidTank getTankInventory();

    @ModifyExpressionValue(method = "feed", require = 0, at = @At(value = "INVOKE",
            target = "Ldev/simulated_team/simulated/service/SimItemService;getBurnTime(Lnet/minecraft/world/item/ItemStack;)I"))
    private int tfcr$bucketTime(int furnaceTicks, @Share("mapped") LocalBooleanRef mapped,
                                @Share("hot") LocalBooleanRef hot) {
        var fuel = PortableFuel.forFluid(getTankInventory().getFluid().getFluid());
        if (fuel == null) return furnaceTicks;
        mapped.set(true);
        hot.set(fuel.superheated());
        return fuel.ticks();
    }

    // This runs after the tank drains. Read the grade saved in this invocation.
    @ModifyExpressionValue(method = "feed", require = 0, at = @At(value = "INVOKE",
            target = "Ldev/simulated_team/simulated/service/SimItemService;getSuperheatedBurnTime(Lnet/minecraft/world/item/ItemStack;)I"))
    private int tfcr$bucketGrade(int original, @Share("mapped") LocalBooleanRef mapped,
                                 @Share("hot") LocalBooleanRef hot) {
        return mapped.get() ? (hot.get() ? 1 : 0) : original;
    }
}
