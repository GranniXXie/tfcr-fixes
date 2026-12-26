package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * JourneyMap TFC Integration checks the ticket level before reading a map
 * sample. After a teleport that ticket may still be waiting for generation.
 * Capture a ready chunk for this iteration only. Missing samples are populated
 * by the addon's own ChunkEvent.Load listener and included on the next request.
 */
@Pseudo
@Mixin(targets = "com.yukimods.journeymap.tfcintegration.plugin.server.ServerCache", remap = false)
public abstract class MapWarmupMixin {
    // The distributed 1.0.3 jar declares 1.0.1 in neoforge.mods.toml.
    @Unique private final boolean tfcr$readySamples = tfcr$supportsMapWarmup();

    @Unique
    private static boolean tfcr$supportsMapWarmup() {
        if (Boolean.getBoolean("tfcr.stockMapWarmup")) return false;
        var addon = ModList.get().getModContainerById("journeymaptfcintegration");
        return addon.isPresent() && "1.0.1".equals(addon.get().getModInfo().getVersion().toString());
    }

    @WrapOperation(method = "warmup(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;I)V",
            at = @At(value = "INVOKE", target =
                "Lnet/minecraft/server/level/ServerChunkCache;hasChunk(II)Z"), require = 0)
    private boolean tfcr$readyForMap(ServerChunkCache source, int x, int z, Operation<Boolean> hasChunk,
            @Share("tfcr$mapSample") LocalRef<LevelChunk> sample) {
        sample.set(null);
        if (!hasChunk.call(source, x, z)) return false;
        if (!tfcr$readySamples) return true;
        LevelChunk ready = source.getChunkNow(x, z);
        if (ready == null) return false;
        sample.set(ready);
        return true;
    }

    @WrapOperation(method = "warmup(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;I)V",
            at = @At(value = "INVOKE", target =
                "Lnet/minecraft/server/level/ServerLevel;getChunk(II)Lnet/minecraft/world/level/chunk/LevelChunk;"),
            require = 0)
    private LevelChunk tfcr$mapSample(ServerLevel level, int x, int z, Operation<LevelChunk> getChunk,
            @Share("tfcr$mapSample") LocalRef<LevelChunk> sample) {
        LevelChunk ready = sample.get();
        sample.set(null);
        if (ready != null && ready.getLevel() == level && ready.getPos().x == x && ready.getPos().z == z) {
            return ready;
        }
        return getChunk.call(level, x, z);
    }
}
