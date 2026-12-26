package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tfcr.tfcrfixes.RockSamples;
import net.dries007.tfc.world.settings.RockLayerSettings;
import net.dries007.tfc.world.settings.RockSettings;
import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RockLayerSettings.class, remap = false)
public abstract class RockSamplesMixin {
    @Unique private final RockSamples tfcr$rocks = RockSamples.create();

    // TFC 4.2.16 seeds a new local random source from area and walks this table
    // to the requested layer. Resolve the chosen holder every time, including on hits.
    @WrapMethod(method = "sampleAtLayer(II)Lnet/dries007/tfc/world/settings/RockSettings;", require = 0)
    private RockSettings tfcr$sample(int area, int layer, Operation<RockSettings> original) {
        Holder<RockSettings> pick = tfcr$rocks == null ? null : tfcr$rocks.find(area, layer);
        return pick == null ? original.call(area, layer) : pick.value();
    }

    @ModifyExpressionValue(method = "sampleAtLayer(II)Lnet/dries007/tfc/world/settings/RockSettings;",
        at = @At(value = "FIELD", target = "Lnet/dries007/tfc/world/settings/RockLayerSettings$Layer;rock:Lnet/minecraft/core/Holder;"),
        require = 0)
    private Holder<RockSettings> tfcr$remember(Holder<RockSettings> rock, int area, int layer) {
        if (tfcr$rocks != null) tfcr$rocks.remember(area, layer, rock);
        return rock;
    }
}
