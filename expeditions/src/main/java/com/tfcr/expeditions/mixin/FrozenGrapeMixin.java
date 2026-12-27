package com.tfcr.expeditions.mixin;

import com.tfcr.expeditions.IceAge;
import com.eerussianguy.firmalife.common.blockentities.GrapePlantBlockEntity;
import net.dries007.tfc.util.calendar.Calendars;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GrapePlantBlockEntity.class, remap = false)
public abstract class FrozenGrapeMixin {
    @Inject(method = "tryUpdate", at = @At("HEAD"), cancellable = true)
    private void tfcr$stopGrapes(CallbackInfo ci) {
        GrapePlantBlockEntity plant = (GrapePlantBlockEntity) (Object) this;
        if (!IceAge.sealed(plant.getLevel())) return;
        plant.setLastGrowthTick(Calendars.SERVER.getTicks());
        ci.cancel();
    }
}
