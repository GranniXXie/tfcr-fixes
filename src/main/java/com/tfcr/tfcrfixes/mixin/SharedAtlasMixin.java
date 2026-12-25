package com.tfcr.tfcrfixes.mixin;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * JourneyMap Shared Maps 1.8. Keep the upstream file format, per-team visibility,
 * incremental writer and merge rules. A server can have years of dormant parties.
 * Index their directories, then let JM read each one before first access. Never
 * hand an empty or partially read bucket to the compacting writer.
 */
@Pseudo
@Mixin(targets = "com.jmsharedmaps.server.ServerTileCache", remap = false)
public abstract class SharedAtlasMixin {
    @Shadow @Final private Map<String, ?> buckets;
    @Shadow private void loadBucket(String id, Path dir) throws IOException { throw new AssertionError(); }

    @Unique private final Map<String, Path> tfcr$waiting = new HashMap<>();
    @Unique private final Set<String> tfcr$failed = new HashSet<>();
    @Unique private boolean tfcr$scanning;

    @Inject(method = "load", at = @At("HEAD"))
    private void tfcr$startServer(MinecraftServer server, CallbackInfo ci) {
        // Only a normal server load may defer. The offline migration command
        // calls loadFromRoot directly and must always see every team.
        tfcr$scanning = !Boolean.getBoolean("tfcr.eagerSharedMaps")
                && ModList.get().getModContainerById("jmsharedmaps")
                .map(m -> m.getModInfo().getVersion().toString().equals("1.8-neoforge"))
                .orElse(false);
    }

    @Inject(method = "loadFromRoot", at = @At("HEAD"))
    private void tfcr$newRoot(Path root, CallbackInfo ci) {
        tfcr$waiting.clear();
        tfcr$failed.clear();
    }

    @Inject(method = "loadBucket", at = @At("HEAD"), cancellable = true)
    private void tfcr$remember(String id, Path dir, CallbackInfo ci) {
        if (tfcr$scanning && id.startsWith("teams/")) {
            tfcr$waiting.put(id, dir);
            ci.cancel();
        }
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void tfcr$ready(MinecraftServer server, CallbackInfo ci) {
        tfcr$scanning = false;
        if (!tfcr$waiting.isEmpty()) {
            LogUtils.getLogger().info("Indexed {} team atlases for first use", tfcr$waiting.size());
        }
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void tfcr$clear(CallbackInfo ci) {
        tfcr$scanning = false;
        tfcr$waiting.clear();
        tfcr$failed.clear();
    }

    @Unique
    private synchronized boolean tfcr$open(String id) {
        Path path = tfcr$waiting.remove(id);
        if (path == null) return !tfcr$failed.contains(id);
        try {
            loadBucket(id, path);
            return true;
        } catch (IOException | UncheckedIOException ex) {
            buckets.remove(id);
            tfcr$failed.add(id);
            LogUtils.getLogger().error("Skipping unreadable shared atlas until server restart: {}", id, ex);
            return false;
        }
    }

    @Inject(method = "bucketTiles", at = @At("HEAD"), cancellable = true)
    private void tfcr$catalog(String id, CallbackInfoReturnable<?> ci) {
        if (!tfcr$open(id)) ci.setReturnValue(null);
    }

    @Inject(method = "snapshot", at = @At("HEAD"), cancellable = true)
    private void tfcr$party(String id, CallbackInfoReturnable<List<?>> ci) {
        if (!tfcr$open(id)) ci.setReturnValue(List.of());
    }

    @Inject(method = "putIfNewer", at = @At("HEAD"), cancellable = true)
    private void tfcr$preserve(String id, @Coerce Object tile, CallbackInfoReturnable<Boolean> ci) {
        if (!tfcr$open(id)) ci.setReturnValue(false);
    }
}
