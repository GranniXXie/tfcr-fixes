package com.tfcr.tfcrfixes.mixin;

import java.io.File;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First launch only. Never overwrite a player's profile, including after an upgrade. */
@Mixin(Options.class)
public abstract class FirstRunDistanceMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void tfcr$lightDefaults(Minecraft game, File directory, CallbackInfo ci) {
        var options = (Options)(Object)this;
        if (options.getFile().exists() || Runtime.getRuntime().maxMemory() > (5120L << 20)) return;
        options.renderDistance().set(6);
        options.simulationDistance().set(5);
        options.entityDistanceScaling().set(0.75);
        options.entityShadows().set(false);
        options.graphicsMode().set(GraphicsStatus.FAST);
        options.particles().set(ParticleStatus.DECREASED);
        options.biomeBlendRadius().set(1);
        options.enableVsync().set(false);
        options.framerateLimit().set(90);
    }
}
