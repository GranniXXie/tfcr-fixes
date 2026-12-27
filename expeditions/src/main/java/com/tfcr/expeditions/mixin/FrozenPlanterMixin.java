package com.tfcr.expeditions.mixin;

import com.tfcr.expeditions.IceAge;
import com.eerussianguy.firmalife.common.blockentities.LargePlanterBlockEntity;
import com.eerussianguy.firmalife.common.util.Mechanics;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Mechanics.class, remap = false)
public abstract class FrozenPlanterMixin {
    // Random ticks and calendar catch-up share this entry. Reject the entire
    // batch before the loop and advance its cursor in the original tick units.
    @Inject(method = "growthTick", at = @At("HEAD"), cancellable = true)
    private static void tfcr$stopGrowth(Level level, BlockPos pos, BlockState state,
            LargePlanterBlockEntity plant, CallbackInfoReturnable<Boolean> cir) {
        if (!IceAge.sealed(level)) return;
        plant.setLastGrowthTick(Calendars.SERVER.getTicks());
        cir.setReturnValue(false);
    }
}
