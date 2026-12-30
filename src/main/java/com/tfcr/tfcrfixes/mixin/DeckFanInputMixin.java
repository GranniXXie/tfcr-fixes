package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.tfcr.tfcrfixes.DeckThermal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.orion.create_cold_sweat.blockeffects.EncasedFan", remap = false)
public abstract class DeckFanInputMixin {
    @WrapOperation(method = DeckThermal.FAN_CALL, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;position()Lnet/minecraft/world/phys/Vec3;"),
            require = 1, allow = 1)
    private Vec3 tfcr$deckFeet(LivingEntity subject, Operation<Vec3> original) {
        var local = DeckThermal.localFeet(subject);
        return local == null ? original.call(subject) : local;
    }

    @WrapOperation(method = DeckThermal.FAN_CALL, at = @At(value = "INVOKE",
            target = "Lcom/momosoftworks/coldsweat/api/util/Temperature;get(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lcom/momosoftworks/coldsweat/api/util/Temperature$Trait;)D"), require = 1, allow = 1)
    private double tfcr$deckTemperature(LivingEntity subject, Temperature.Trait trait, Operation<Double> original) {
        LivingEntity owner = trait == Temperature.Trait.WORLD ? DeckThermal.temperatureOwner(subject) : subject;
        return original.call(owner, trait);
    }
}
