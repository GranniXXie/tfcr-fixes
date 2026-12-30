package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tfcr.tfcrfixes.client.AirshipMapZoom;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.sprocketgames.create_aeronautics_automated_logistics.client.map.MapMarkerRenderUtil", remap = false)
abstract class AirshipMapIconMixin {
    @ModifyExpressionValue(method = "drawMarker(Lnet/minecraft/client/gui/GuiGraphics;Lnet/sprocketgames/create_aeronautics_automated_logistics/map/ShipMapMarker;II)V",
        at = @At(value = "INVOKE", target = "Lnet/sprocketgames/create_aeronautics_automated_logistics/client/map/MapMarkerRenderUtil;iconFor(Lnet/sprocketgames/create_aeronautics_automated_logistics/route/TransportMode;)Lnet/minecraft/resources/ResourceLocation;"),
        require = 0)
    private static ResourceLocation tfcr$airshipOverview(ResourceLocation texture, @Local(argsOnly = true) GuiGraphics graphics) {
        return AirshipMapZoom.center(texture, graphics);
    }
}
