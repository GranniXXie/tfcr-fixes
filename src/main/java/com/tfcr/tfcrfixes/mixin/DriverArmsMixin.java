package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.client.DrivingPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerModel.class, remap = false)
public abstract class DriverArmsMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void tfcr$holdReins(LivingEntity living, float walk, float stride, float age,
                                float yaw, float pitch, CallbackInfo ci) {
        if (living instanceof Player driver) DrivingPose.apply((PlayerModel<?>)(Object)this, driver, age);
    }
}
