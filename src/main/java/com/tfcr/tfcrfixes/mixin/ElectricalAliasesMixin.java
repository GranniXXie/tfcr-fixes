package com.tfcr.tfcrfixes.mixin;

import mezz.jei.api.registration.IIngredientAliasRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pack's 1.1.1 CEE build calls an internal JEI class moved in 19.76. Use the public API. */
@Pseudo
@Mixin(targets = "com.george_vi.electroenergetics.compat.CEEJEI", remap = false)
public abstract class ElectricalAliasesMixin {
    @Inject(method = "registerIngredientAliases", at = @At("HEAD"), cancellable = true)
    private void tfcr$registerElectricalAliases(IIngredientAliasRegistration registry, CallbackInfo callback) {
        tfcr$alias(registry, "sulfur_hexafluoride_breaker", "sf6");
        tfcr$alias(registry, "high_voltage_switch", "hv switch");
        tfcr$alias(registry, "high_voltage_capacitor", "hv capacitor");
        tfcr$alias(registry, "alternator_rotor", "generator");
        tfcr$alias(registry, "stator", "generator");
        tfcr$alias(registry, "alternator_brushes", "generator");
        tfcr$alias(registry, "three_phase_alternator_brushes", "generator");
        callback.cancel();
    }

    @Unique
    private static void tfcr$alias(IIngredientAliasRegistration registry, String path, String alias) {
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("electroenergetics", path))
                .ifPresent(item -> registry.addAlias(item, alias));
    }
}
