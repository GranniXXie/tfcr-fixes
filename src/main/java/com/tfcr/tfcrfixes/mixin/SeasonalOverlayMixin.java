package com.tfcr.tfcrfixes.mixin;

import net.neoforged.fml.loading.LoadingModList;
import net.rasanovum.roxy.tfc.TfcVoxyBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Compact reserves the upper half of Voxy's packed IDs for seasonal models,
 * snow and ice. Roxy sees the underlying block state via the unwrapped mapper,
 * so a second colour variant there would replace the finished overlay.
 * Keep the original baked ID for those voxels, including the adjacent faces.
 */
@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.rendering.building.RenderDataFactory", remap = false)
public abstract class SeasonalOverlayMixin {
    @Unique private static final boolean tfcr$compactActive =
            LoadingModList.get().getModFileById("eclipticseasons_voxycompact") != null;

    @Redirect(method = "prepareSectionData", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/rasanovum/roxy/tfc/TfcVoxyBridge;resolveModel(ILjava/lang/Object;JI)I"))
    private int tfcr$keepOverlay(int original, Object renderer, long voxel, int index) {
        if (tfcr$compactActive && (voxel & (1L << 46)) != 0L) return original;
        return TfcVoxyBridge.resolveModel(original, renderer, voxel, index);
    }

    @Redirect(method = {
            "generateYZOpaqueOuterGeometry", "generateYZFluidOuterGeometry", "generateYZNonOpaqueOuterGeometry",
            "generateXOuterOpaqueGeometry", "generateXOuterFluidGeometry", "generateXNonOpaqueOuterGeometry"
    }, require = 0, at = @At(value = "INVOKE",
            target = "Lnet/rasanovum/roxy/tfc/TfcVoxyBridge;neighborResolved(Ljava/lang/Object;IILjava/lang/Object;)I"))
    private int tfcr$keepNeighbor(Object factory, int blockId, int original, Object renderer) {
        if (tfcr$compactActive && blockId >= (1 << 19)) return original;
        return TfcVoxyBridge.neighborResolved(factory, blockId, original, renderer);
    }
}
