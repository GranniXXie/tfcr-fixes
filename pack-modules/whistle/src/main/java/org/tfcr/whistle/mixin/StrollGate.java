package org.tfcr.whistle.mixin;

import net.dries007.tfc.common.entities.livestock.horse.TFCHorse;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.tfcr.whistle.RecallGuard;

@Mixin(RandomStrollGoal.class)
abstract class StrollGate {
    @Shadow @Final protected PathfinderMob mob;

    @Inject(method = "canUse()Z", at = @At("RETURN"), cancellable = true, require = 1)
    private void keepActiveRecall(CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() || !(mob instanceof TFCHorse horse)) return;
        // Subclasses can use this goal for other purposes. Gate only vanilla idle wandering.
        Class<?> type = getClass();
        if ((type == RandomStrollGoal.class || type == WaterAvoidingRandomStrollGoal.class)
                && RecallGuard.blocks(horse)) result.setReturnValue(false);
    }
}
