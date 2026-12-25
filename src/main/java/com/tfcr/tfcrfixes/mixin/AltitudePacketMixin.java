package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.FlightScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Preserve the original packet, nearby-block and permission checks. */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.network.packets.ConfigureAltitudeSensorPacket", remap = false)
public abstract class AltitudePacketMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/Mth;clamp(FFF)F"), require = 2)
    private static float tfcr$signal(float signal, float lower, float upper) {
        return FlightScale.bound(signal);
    }
}
