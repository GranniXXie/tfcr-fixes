package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.tfcrfixes.PortableFuel;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.aeronauticaldiesel.content.FuelBucketLookup", remap = false)
public abstract class AircraftTankLookupMixin {
    // AD retains its fluid tag and bucket checks. Some valid fluids have no furnace value.
    @ModifyExpressionValue(method = "isFuel", require = 0, at = @At(value = "INVOKE",
            target = "Ldev/simulated_team/simulated/service/SimItemService;getBurnTime(Lnet/minecraft/world/item/ItemStack;)I"))
    private static int tfcr$allowEngineFuels(int furnaceTicks, Fluid fluid) {
        var fuel = PortableFuel.forFluid(fluid);
        return fuel == null ? furnaceTicks : fuel.ticks();
    }
}
