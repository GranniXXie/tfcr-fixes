package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.tfcrfixes.client.AirshipMapZoom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.sprocketgames.create_aeronautics_automated_logistics.client.map.FtbChunksLargeMapOverlayRenderer", remap = false)
abstract class AirshipFtbZoomMixin {
    @ModifyExpressionValue(method = "render(Lnet/neoforged/neoforge/client/event/ScreenEvent$Render$Post;)V",
        at = @At(value = "INVOKE", target = "Ldev/ftb/mods/ftbchunks/client/gui/LargeMapScreen;getRegionTileSize()I"),
        require = 0)
    private static int tfcr$airshipFtbZoom(int tile) {
        return AirshipMapZoom.ftb(tile);
    }
}
