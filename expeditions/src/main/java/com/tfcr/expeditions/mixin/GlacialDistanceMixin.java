package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tfcr.expeditions.IceAge;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "me.xuan.estfc.client.DistantTemperature", remap = false)
public abstract class GlacialDistanceMixin {
    @ModifyReturnValue(method = "distantTemperature", at = @At("RETURN"))
    private static Float tfcr$surface(Float raw, Level level, @Coerce Object sample, int y) {
        if (raw == null) return null;
        return IceAge.reduce(raw, level, y, Calendars.get(level).getCalendarTicks());
    }
}
