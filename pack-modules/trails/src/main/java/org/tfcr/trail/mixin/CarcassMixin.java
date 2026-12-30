package org.tfcr.trail.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.tfcr.trail.Butchery;

@Mixin(targets = "com.medieval.carcasses.LargeAnimalCarcasses", remap = false)
abstract class CarcassMixin {
    @Unique private static final String TFCR_TRAIL_PROCESS = "process(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)V";
    @Unique private static final String TFCR_TRAIL_ROLL = "Lcom/medieval/carcasses/ProcessingConfig$Reward;roll()I";

    // The first cancellation protects an existing carcass. Only the second creates one.
    @Inject(method = "death(Lnet/neoforged/neoforge/event/entity/living/LivingDeathEvent;)V",
            at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
                    target = "Lnet/neoforged/neoforge/event/entity/living/LivingDeathEvent;setCanceled(Z)V"),
            require = 1, allow = 1)
    private void tfcrTrail$converted(LivingDeathEvent event, CallbackInfo ci) {
        Butchery.converted(event);
    }

    // Roll #0 determines the whole legacy batch. Roll #1 is for bones and is untouched.
    @Redirect(method = TFCR_TRAIL_PROCESS, at = @At(value = "INVOKE", target = TFCR_TRAIL_ROLL, ordinal = 0),
            require = 1, allow = 1)
    private static int tfcrTrail$batch(@Coerce Object reward, Entity entity, Player player, InteractionHand hand) {
        return tfcrTrail$meat((RewardAccess) reward, entity);
    }

    // Roll #2 determines each cut. Field Butchery still applies its tool penalty afterwards.
    @Redirect(method = TFCR_TRAIL_PROCESS, at = @At(value = "INVOKE", target = TFCR_TRAIL_ROLL, ordinal = 2),
            require = 1, allow = 1)
    private static int tfcrTrail$cut(@Coerce Object reward, Entity entity, Player player, InteractionHand hand) {
        return tfcrTrail$meat((RewardAccess) reward, entity);
    }

    @Unique
    private static int tfcrTrail$meat(RewardAccess reward, Entity entity) {
        return Butchery.meat(entity, reward.tfcrTrail$roll(), reward.tfcrTrail$getMin(), reward.tfcrTrail$getMax());
    }
}
