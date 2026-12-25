package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.client.DrivingPose;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.atl4s.harness.HarnessClient$HitchRenderer", remap = false)
public abstract class DriverReinsMixin {
    @Inject(method = "reinsHand", at = @At("RETURN"), cancellable = true)
    private static void tfcr$gripPoint(Player driver, float partialTick, InteractionHand hand,
                                       CallbackInfoReturnable<Vec3> result) {
        result.setReturnValue(DrivingPose.wrist(driver, partialTick, hand, result.getReturnValue()));
    }
}
