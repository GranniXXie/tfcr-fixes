package org.tfcr.trail.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** ProcessingConfig.Reward is package-private in Field Butchery 0.1.0-beta. */
@Mixin(targets = "com.medieval.carcasses.ProcessingConfig$Reward", remap = false)
public interface RewardAccess {
    @Accessor("min") int tfcrTrail$getMin();
    @Accessor("max") int tfcrTrail$getMax();
    @Invoker("roll") int tfcrTrail$roll();
}
