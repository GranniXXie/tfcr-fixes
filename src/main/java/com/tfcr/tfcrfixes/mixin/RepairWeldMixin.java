package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.AnvilRepairs;
import net.dries007.tfc.common.blockentities.AnvilBlockEntity;
import net.dries007.tfc.common.blockentities.AnvilBlockEntity.WeldStatus;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keep ordinary recipes, including their rejection messages, ahead of repairs. */
@Mixin(value = AnvilBlockEntity.class, remap = false)
abstract class RepairWeldMixin {
    @Inject(method = "getWeldStatus", at = @At("RETURN"), cancellable = true, require = 1)
    private void tfcr$checkRepair(CallbackInfoReturnable<WeldStatus> cir) {
        if (cir.getReturnValue() != WeldStatus.PROBLEM_UNKNOWN) return;
        var plan = AnvilRepairs.inspect((AnvilBlockEntity) (Object) this);
        if (plan != null) cir.setReturnValue(plan.status());
    }

    @Inject(method = "weld", at = @At("RETURN"), cancellable = true, require = 1)
    private void tfcr$weldRepair(Player player, CallbackInfoReturnable<InteractionResult> cir) {
        if (cir.getReturnValue() != InteractionResult.PASS) return;
        var result = AnvilRepairs.apply((AnvilBlockEntity) (Object) this, player);
        if (result != InteractionResult.PASS) cir.setReturnValue(result);
    }
}
