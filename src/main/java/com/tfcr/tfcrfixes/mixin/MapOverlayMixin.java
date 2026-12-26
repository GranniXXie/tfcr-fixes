package com.tfcr.tfcrfixes.mixin;

import java.lang.ref.WeakReference;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The addon's client renderer lives longer than any one connection. */
@Pseudo
@Mixin(targets = "com.yukimods.journeymap.tfcintegration.plugin.client.OverlayRenderer", remap = false)
public abstract class MapOverlayMixin {
    @Shadow private ResourceKey<Level> currentDimension;
    @Shadow public abstract void clearAll();
    @Shadow public abstract void toggleOverlay(String id, boolean active);

    @Unique private static WeakReference<MapOverlayMixin> tfcr$renderer;
    @Unique private String tfcr$selected;
    @Unique private boolean tfcr$restore;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void tfcr$watchSession(CallbackInfo ci) {
        if (Boolean.getBoolean("tfcr.stockMapOverlay")) return;
        var addon = ModList.get().getModContainerById("journeymaptfcintegration");
        if (addon.isEmpty() || !"1.0.1".equals(addon.get().getModInfo().getVersion().toString())) return;
        if (tfcr$renderer == null) {
            NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, MapOverlayMixin::tfcr$logout);
        }
        tfcr$renderer = new WeakReference<>(this);
    }

    @Unique
    private static void tfcr$logout(ClientPlayerNetworkEvent.LoggingOut event) {
        var renderer = tfcr$renderer.get();
        if (renderer != null && event.getPlayer() != null) renderer.tfcr$forgetWorld();
    }

    @Unique
    private void tfcr$forgetWorld() {
        // This is OverlayRenderer.clearAll, not ServerCache.clearAll. No world files are touched.
        clearAll();
        tfcr$restore = tfcr$selected != null;
        // An enabled layer needs a fresh packet even when the dimension key stays the same.
        // An inactive layer can wait for the next ordinary button press.
        if (tfcr$restore) currentDimension = null;
    }

    @Inject(method = "toggleOverlay(Ljava/lang/String;Z)V", at = @At("RETURN"), require = 0)
    private void tfcr$rememberLayer(String id, boolean active, CallbackInfo ci) {
        tfcr$selected = active ? id : null;
    }

    @Inject(method = "onDimensionChange(Lnet/minecraft/resources/ResourceKey;)V", at = @At("RETURN"), require = 0)
    private void tfcr$restoreLayer(ResourceKey<Level> dimension, CallbackInfo ci) {
        if (!tfcr$restore || !Level.OVERWORLD.equals(dimension)) return;
        tfcr$restore = false;
        // Stock onDisplayUpdate already sent the request and cleared the old shapes.
        if (tfcr$selected != null) toggleOverlay(tfcr$selected, true);
    }
}
