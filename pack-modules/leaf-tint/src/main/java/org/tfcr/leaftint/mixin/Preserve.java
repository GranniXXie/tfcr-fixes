package org.tfcr.leaftint.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.model.bakery.SoftwareModelTextureBakery", priority = 850, remap = false)
abstract class Preserve {
    // Roxy disables biome lookup for tinted variants. Losing the CPU tint leaves those quads gray.
    @ModifyExpressionValue(method = "bakeBlockModel", at = @At(value = "INVOKE",
        target = "Lnet/rasanovum/roxy/bridge/RoxyModelTintBridge;metadata(Ljava/lang/Object;Ljava/lang/Object;I)I"), require = 0)
    private int tfcr$preserve(int value, @Local(argsOnly = true) BlockState state, @Local(ordinal = 0) int raw,
            @Share(value = "leaf", namespace = "tfcr_leaf_tint") LocalIntRef baked) {
        int rgb = baked.get();
        if ((rgb & 8) == 0 || (raw & 8) != 0 || value != (raw | 4)) return value;
        // Fallen leaves and fruit models have their own seasonal handling.
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getPath().startsWith("wood/leaves/")) return value;
        return switch (id.getNamespace()) {
            case "tfc", "afc" -> rgb;
            default -> value;
        };
    }
}
