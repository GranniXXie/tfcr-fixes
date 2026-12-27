package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.SableHoldingRegions;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.nio.file.Path;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In Sable 2.0.7, opening a missing holding region for a read creates a file.
 * An empty region returns null but still gets padded and forced at the next save. */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelStorage", remap = false)
public abstract class SableRegionReadMixin {
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<?> regionCache;
    @Shadow private Path getPath(ChunkPos pos) { throw new AssertionError(); }

    @Unique private final LongOpenHashSet tfcr$emptyRegions = new LongOpenHashSet();
    @Unique private final Thread tfcr$storageOwner = Thread.currentThread();
    @Unique private volatile boolean tfcr$stockReads = true;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tfcr$checkVersion(Path folder, CallbackInfo ci) {
        var sable = ModList.get().getModContainerById("sable");
        tfcr$stockReads = Boolean.getBoolean("tfcr.stockSableStorage") || sable.isEmpty()
                || !"2.0.7".equals(sable.get().getModInfo().getVersion().toString());
    }

    @Unique private boolean tfcr$useIndex() {
        if (Thread.currentThread() != tfcr$storageOwner) tfcr$stockReads = true;
        return !tfcr$stockReads;
    }

    @Inject(method = "attemptLoadHoldingChunk", at = @At("HEAD"), cancellable = true)
    private void tfcr$skipEmpty(ChunkPos pos, CallbackInfoReturnable<?> result) {
        if (!tfcr$useIndex()) return;
        long key = ChunkPos.asLong(pos.getRegionX(), pos.getRegionZ());
        if (!tfcr$emptyRegions.contains(key)) {
            // Keep cached data, links and inconclusive I/O on the original path.
            if (regionCache.containsKey(key) || !SableHoldingRegions.empty(getPath(pos))) return;
            if (tfcr$emptyRegions.size() >= 128) tfcr$emptyRegions.clear();
            tfcr$emptyRegions.add(key);
        }
        result.setReturnValue(null);
    }

    // All holding-region writes and removals in 2.0.7 open the region here.
    @Inject(method = "getRegionFile", at = @At("HEAD"))
    private void tfcr$onRegionOpen(ChunkPos pos, CallbackInfoReturnable<?> result) {
        if (tfcr$useIndex() && !tfcr$emptyRegions.isEmpty()) {
            tfcr$emptyRegions.remove(ChunkPos.asLong(pos.getRegionX(), pos.getRegionZ()));
        }
    }

    @Inject(method = { "flush", "pruneCache", "close" }, at = @At("HEAD"), require = 3)
    private void tfcr$clearIndex(CallbackInfo ci) {
        if (tfcr$useIndex()) tfcr$emptyRegions.clear();
    }
}
