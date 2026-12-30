package org.tfcr.leaftint.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.model.bakery.SoftwareModelTextureBakery", priority = 1100, remap = false)
abstract class Capture {
    // Save Roxy's CPU tint before VoxyCompact asks for a biome colour.
    @WrapOperation(method = "bakeBlockModel", at = @At(value = "INVOKE",
        target = "Lnet/rasanovum/roxy/bridge/RoxyModelTintBridge;metadata(Ljava/lang/Object;Ljava/lang/Object;I)I"), require = 0)
    private int tfcr$capture(Object block, Object face, int raw, Operation<Integer> original,
            @Share(value = "leaf", namespace = "tfcr_leaf_tint") LocalIntRef baked) {
        int result = original.call(block, face, raw);
        if (face instanceof BakedQuad q && !q.isTinted() && block instanceof BlockState state
                && q.getSprite() != null && (raw & 8) == 0) {
            var sprite = q.getSprite().contents().name();
            if ("afc".equals(sprite.getNamespace()) && "block/wood/leaves/blooming/columnar_araucaria".equals(sprite.getPath())
                    && BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().equals("afc:wood/leaves/columnar_araucaria")) {
                // Keep the original flower coverage (22 extra side texels here). Dropping the
                // crossed quads shows sky through this tree. Query the canopy tint on a
                // temporary quad, never mutating the original model or the texture atlas.
                var canopy = new BakedQuad(q.getVertices(), 0, q.getDirection(), q.getSprite(), q.isShade(), q.hasAmbientOcclusion());
                int tint = original.call(block, canopy, raw);
                if ((tint & 8) != 0) {
                    // Roxy stores RGB at bit 4. The petals average twice as much red as
                    // green. Neutralize the excess red on this sprite in the LOD only.
                    int red = (tint >>> 20) & 255;
                    result = (tint & ~(255 << 20)) | ((red / 2) << 20);
                }
            }
        }
        baked.set(result);
        return result;
    }
}
