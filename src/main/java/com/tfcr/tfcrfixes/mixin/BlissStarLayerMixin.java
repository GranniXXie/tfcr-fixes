package com.tfcr.tfcrfixes.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tfcr.tfcrfixes.client.BlissSky;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bliss draws its own stars. The extra, depth-disabled star pass can cover foreground terrain. */
@Pseudo
@Mixin(targets = "dev.devce.rocketnautics.client.SkyHandler", remap = false)
public abstract class BlissStarLayerMixin {
    @Inject(method = "renderSpaceStars", at = @At("HEAD"), cancellable = true)
    private static void tfcr$groundStars(PoseStack stack, float visibility, Camera camera,
                                          float angle, CallbackInfo callback) {
        var level = Minecraft.getInstance().level;
        // Cosmonautics begins its high-altitude sky transition at 1000 in the Overworld.
        if (level != null && level.dimension() == Level.OVERWORLD && camera.getPosition().y < 1000
                && BlissSky.isActive()) {
            callback.cancel();
        }
    }
}
