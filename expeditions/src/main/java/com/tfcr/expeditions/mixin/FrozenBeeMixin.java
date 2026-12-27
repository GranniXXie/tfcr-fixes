package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.expeditions.IceAge;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla bees advance the age property directly. Only suppress the crop goal.
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeGrowCropGoal", remap = false)
public abstract class FrozenBeeMixin {
    @WrapOperation(method = "canBeeUse", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/Bee;getCropsGrownSincePollination()I"))
    private int tfcr$cropLimit(Bee bee, Operation<Integer> original) {
        return IceAge.sealed(bee.level()) ? 10 : original.call(bee);
    }
}
