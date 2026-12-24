package com.tfcr.tfcrfixes.mixin;

import net.dries007.tfc.common.entities.livestock.Age;
import net.dries007.tfc.common.entities.livestock.TFCAnimalProperties;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The draft tag selects species, not individual domestication or ownership. */
@Pseudo
@Mixin(targets = "dev.atl4s.harness.DraftAnimals", remap = false)
public abstract class HarnessLivestockMixin {
    // 0.2.0 calls eligible both from canHarness and when ticking an existing team.
    // Never grant eligibility; leave the tag, leash and player UUID checks in place.
    @Inject(method = "eligible(Lnet/minecraft/world/entity/Mob;)Z", at = @At("RETURN"),
            cancellable = true, remap = false)
    private static void tfcr_fixes$requireLivestock(Mob mob, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            return;
        }
        boolean familiar = mob instanceof TFCAnimalProperties animal
                && animal.getAgeType() == Age.ADULT
                && animal.getFamiliarity() >= TFCAnimalProperties.READY_TO_MATE_FAMILIARITY;
        // TFC horses can pass isTamed before a rider has actually claimed them.
        if (!familiar || (mob instanceof AbstractHorse horse && (!horse.isTamed() || horse.getOwnerUUID() == null))) {
            cir.setReturnValue(false);
        }
    }
}
