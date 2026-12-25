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

/** Restrict the optional world-generation fallback to distinct warm-climate animals.
 * Existing animals, vanilla spawns, breeding, buckets and spawn eggs retain upstream rules.
 */
public final class WildClimate {
    private static final Set<String> SUPPORTED = Set.of("rhino", "hippo", "monitor", "large_snake");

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
        if (habitat == null) return null;
        return switch (id.getPath()) {
            case "rhino" -> habitat == Biomes.SAVANNA || habitat == Biomes.JUNGLE ? habitat : null;
            case "hippo" -> habitat == Biomes.SWAMP && hasFreshWater(chunk, pos) ? habitat : null;
            case "monitor" -> habitat == Biomes.SAVANNA || habitat == Biomes.DESERT
                    || habitat == Biomes.JUNGLE || habitat == Biomes.SWAMP ? habitat : null;
            case "large_snake" -> habitat == Biomes.JUNGLE || habitat == Biomes.SWAMP ? habitat : null;
            default -> null;
        };
    }

    // Only read the generating chunk. An inland wet biome is not enough for a hippopotamus.
    private static boolean hasFreshWater(ChunkAccess chunk, BlockPos center) {
        var at = new BlockPos.MutableBlockPos();
        int minX = chunk.getPos().getMinBlockX(), minZ = chunk.getPos().getMinBlockZ();
        for (int x = Math.max(center.getX() - 7, minX); x <= Math.min(center.getX() + 7, minX + 15); x++) {
            for (int z = Math.max(center.getZ() - 7, minZ); z <= Math.min(center.getZ() + 7, minZ + 15); z++) {
                for (int y = center.getY(); y >= center.getY() - 3; y--) {
                    var fluid = chunk.getFluidState(at.set(x, y, z));
                    if (fluid.isEmpty()) continue;
                    if (fluid.is(net.minecraft.world.level.material.Fluids.WATER)
                            || BuiltInRegistries.FLUID.getKey(fluid.getType()).toString().equals("tfc:river_water")) return true;
                }
            }
        }
        return false;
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
