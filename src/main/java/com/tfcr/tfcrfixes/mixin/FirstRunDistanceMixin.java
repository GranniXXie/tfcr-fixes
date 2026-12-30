package com.tfcr.tfcrfixes.mixin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.HashSet;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First launch only. Never overwrite a player's profile, including after an upgrade. */
@Mixin(Options.class)
public abstract class FirstRunDistanceMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void tfcr$lightDefaults(Minecraft game, File directory, CallbackInfo ci) {
        var options = (Options)(Object)this;
        if (Runtime.getRuntime().maxMemory() > (5120L << 20) || !tfcr$isFreshProfile(options.getFile())) return;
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

    // PCL 2.13.1.1 may seed language, window mode and offline skin in any order.
    @Unique
    private static boolean tfcr$isFreshProfile(File file) {
        try {
            var path = file.toPath();
            if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) return true;
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) return false;
            try (var in = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
                byte[] bytes = in.readNBytes(257);
                if (bytes.length > 256) return false;
                String text = new String(bytes, StandardCharsets.UTF_8);
                if (text.startsWith("\uFEFF")) text = text.substring(1);
                var seen = new HashSet<String>();
                for (String line : text.split("\r?\n")) {
                    String key = switch (line) {
                        case "lang:zh_cn", "lang:en_us" -> "lang";
                        case "fullscreen:true", "fullscreen:false" -> "fullscreen";
                        case "resourcePacks:[\"vanilla\"]",
                             "resourcePacks:[\"vanilla\",\"file/PCL2 Skin.zip\"]" -> "resourcePacks";
                        default -> null;
                    };
                    if (key == null || !seen.add(key)) return false;
                }
                return seen.contains("lang");
            }
        } catch (IOException | SecurityException e) {
            return false;
        }
    }
}
