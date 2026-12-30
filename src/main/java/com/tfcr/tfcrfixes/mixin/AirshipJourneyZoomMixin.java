package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.tfcrfixes.client.AirshipMapZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.sprocketgames.create_aeronautics_automated_logistics.client.map.JourneyMapFullscreenOverlayRenderer", remap = false)
abstract class AirshipJourneyZoomMixin {
    @ModifyExpressionValue(method = "render(Ljourneymap/api/v2/client/event/FullscreenRenderEvent;)V",
        at = @At(value = "FIELD", target = "Ljourneymap/api/v2/client/util/UIState;blockSize:D"),
        require = 0)
    private static double tfcr$airshipJourneyZoom(double block) {
        return AirshipMapZoom.journey(block);
    }
}
