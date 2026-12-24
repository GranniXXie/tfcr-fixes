package com.tfcr.tfcrfixes;

import java.util.Set;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jetbrains.annotations.Nullable;

/** Map one failed UW terrestrial species lookup to an existing habitat. No changes to biome tags or spawn pools. */
public final class WildClimate {
    private static final Set<String> SUPPORTED = Set.of("boar", "bear", "bison", "rhino", "big_cat", "hippo", "camel", "wildebeest");

    private WildClimate() {}

    @Nullable
    public static ResourceKey<Biome> habitat(ServerLevelAccessor region, Mob mob, String landform) {
        if (region.getLevel().dimension() != Level.OVERWORLD) return null;
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (!"untamedwilds".equals(id.getNamespace()) || !SUPPORTED.contains(id.getPath())) return null;
        BlockPos pos = mob.blockPosition();
        ChunkAccess chunk = region.getChunk(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.EMPTY, false);
        if (chunk == null || pos.getY() <= region.getMinBuildHeight()) return null;
        ChunkData data = ChunkData.get(chunk);
        if (data.status() != ChunkData.Status.FULL) return null;
        BlockPos below = pos.below();
        var ground = chunk.getBlockState(below);
        if (ground.is(BlockTags.LEAVES) || !ground.isFaceSturdy(chunk, below, Direction.UP)
                || !ground.getFluidState().isEmpty() || !chunk.getFluidState(pos).isEmpty()) return null;
        var forest = data.getForestType();
        ResourceKey<Biome> habitat = choose(landform, data.getAverageSeaLevelTemp(pos), data.getAverageRainfall(pos),
                forest.getDensity(), forest.isSavanna(), pos.getY() - region.getSeaLevel());
        if (id.getPath().equals("hippo") && habitat != Biomes.SWAMP) return null;
        if (id.getPath().equals("camel") && habitat != Biomes.DESERT) return null;
        return habitat;
    }

    @Nullable
    static ResourceKey<Biome> choose(String landform, float temperature, float rain, int canopy, boolean savanna, int elevation) {
        if (!Float.isFinite(temperature) || !Float.isFinite(rain) || rain < 0 || elevation < -4) return null;
        if (landform.contains("ocean") || landform.contains("shore") || landform.contains("tidal")
                || landform.equals("sea_stacks") || landform.equals("salt_flats") || landform.equals("guano_island")) return null;
        // Annual climate, not the weather on the day the chunk happened to generate.
        if (temperature <= -10) return Biomes.SNOWY_PLAINS;
        if (rain < 75) return temperature > 12 ? Biomes.DESERT : null;
        if (temperature <= 5) return Biomes.TAIGA;
        if (elevation >= 85 && landform.contains("mountain")) return Biomes.WINDSWEPT_HILLS;
        if (temperature > 18 && rain >= 150 && (landform.contains("marsh") || landform.contains("river")
                || landform.contains("lake") || landform.equals("lowlands") && rain >= 300)) return Biomes.SWAMP;
        if (temperature > 18 && (savanna || rain < 180)) return Biomes.SAVANNA;
        if (temperature > 21 && rain >= 270 && canopy >= 2) return Biomes.JUNGLE;
        return canopy >= 2 ? Biomes.FOREST : Biomes.PLAINS;
    }
}
