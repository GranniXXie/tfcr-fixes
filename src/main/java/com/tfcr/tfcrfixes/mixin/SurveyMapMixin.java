package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.ref.WeakReference;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A carried map scans up to 128 blocks beyond its holder. Asking the level to
 * materialise every pixel's chunk can stop the server during world generation.
 * The existing isEmpty branch leaves the colour unchanged, so walking closer
 * fills in missing terrain and walking away never erases an explored coast.
 */
@Mixin(value = MapItem.class, remap = false)
public abstract class SurveyMapMixin {
    // MapItem is a singleton. Do not keep any level alive through the blank sentinel.
    @Unique private WeakReference<EmptyLevelChunk> tfcr$blank = new WeakReference<>(null);

    @WrapOperation(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getChunk(II)Lnet/minecraft/world/level/chunk/LevelChunk;"),
            require = 0)
    private LevelChunk tfcr$surveyLoaded(Level level, int x, int z, Operation<LevelChunk> original) {
        if (!(level instanceof ServerLevel server)) return original.call(level, x, z);
        LevelChunk live = server.getChunkSource().getChunkNow(x, z);
        if (live != null) return live;

        EmptyLevelChunk blank = tfcr$blank.get();
        if (blank == null || blank.getLevel() != server) {
            blank = new EmptyLevelChunk(server, new ChunkPos(x, z),
                    server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS));
            tfcr$blank = new WeakReference<>(blank);
        }
        return blank;
    }
}
