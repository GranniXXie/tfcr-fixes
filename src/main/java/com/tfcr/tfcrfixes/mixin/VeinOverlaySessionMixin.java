package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import java.io.File;
import java.util.List;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** JourneyMap can announce STOPPED again after disposing its data directory.
 * Pair the save with the directory used at STARTED, never the next save's path. */
@Pseudo
@Mixin(targets = "com.tom.createores.jm.OreVeinsOverlay", remap = false)
public abstract class VeinOverlaySessionMixin {
    @Shadow private Map<?, ?> chunkDataLegacy;
    @Shadow private Map<?, ?> chunkDataAtlas;
    @Shadow private Map<?, ?> chunkOverlays;
    @Shadow private List<?> oreDistanceInfos;
    @Shadow private List<?> oreNearbyInfos;
    @Unique private File tfcr$veinsDirectory;

    @Inject(method = "onMappingStarted", at = @At("HEAD"))
    private void tfcr$begin(CallbackInfo ci) {
        tfcr$veinsDirectory = null;
    }

    @Inject(method = "onMappingStarted", at = @At(value = "NEW", target = "java/io/File"), cancellable = true)
    private void tfcr$remember(CallbackInfo ci, @Local(ordinal = 0) File folder) {
        if (folder == null) ci.cancel();
        else tfcr$veinsDirectory = folder;
    }

    @ModifyExpressionValue(method = "onMappingStopped", at = @At(value = "INVOKE",
        target = "Ljourneymap/api/v2/client/IClientAPI;getDataPath(Ljava/lang/String;)Ljava/io/File;"))
    private File tfcr$originalPath(File last) {
        return tfcr$veinsDirectory;
    }

    @WrapMethod(method = "onMappingStopped")
    private void tfcr$end(Operation<Void> stop) {
        try {
            if (tfcr$veinsDirectory != null) stop.call();
        } finally {
            tfcr$veinsDirectory = null;
            chunkDataLegacy.clear();
            chunkDataAtlas.clear();
            chunkOverlays.clear();
            oreDistanceInfos.clear();
            oreNearbyInfos.clear();
        }
    }
}
