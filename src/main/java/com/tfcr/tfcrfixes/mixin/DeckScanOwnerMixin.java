package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.momosoftworks.coldsweat.api.temperature.modifier.SublevelBlockTempModifier;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.tfcr.tfcrfixes.DeckThermal;
import java.util.function.Function;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = SublevelBlockTempModifier.class, remap = false)
public abstract class DeckScanOwnerMixin implements DeckThermal.Context {
    @Unique private DeckThermal.Scan tfcr$active;
    @Unique private DeckThermal.Receipt tfcr$seen;

    @Override public DeckThermal.Scan tfcr$activeDeckScan() { return tfcr$active; }
    @Override public DeckThermal.Receipt tfcr$lastDeckScan() { return tfcr$seen; }

    @WrapMethod(method = DeckThermal.CALCULATE, require = 1, allow = 1)
    private Function<Double, Double> tfcr$scanOwner(LivingEntity actor, Temperature.Trait trait,
            Operation<Function<Double, Double>> original) {
        var previous = tfcr$active;
        tfcr$seen = null;
        var scan = DeckThermal.start(actor, trait);
        tfcr$active = scan;
        try {
            var result = original.call(actor, trait);
            tfcr$seen = scan == null ? null : scan.receipt();
            return result;
        } finally {
            tfcr$active = previous;
        }
    }
}
