package com.tfcr.expeditions;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import java.util.concurrent.ThreadLocalRandom;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = Expeditions.ID)
public final class SeasonalFrost {
    private static final int PROBES = 8, RADIUS = 32, SEA_DEPTH = 8, BRIGHT = 10;
    private static final boolean SABLE = ModList.get().isLoaded("sable");

    private SeasonalFrost() {}

    /** One player per server tick, at most one placement. No catch-up on login, travel or time skips. */
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (!IceAge.exodus(server) || !server.tickRateManager().runsNormally()) return;
        var level = server.overworld();
        var players = level.players();
        if (players.isEmpty() || level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) <= 0) return;
        var player = players.get(Math.floorMod(server.getTickCount(), players.size()));
        if (!player.isAlive() || player.isSpectator() || player instanceof FakePlayer) return;
        var random = ThreadLocalRandom.current();
        for (int i = 0; i < PROBES; i++) {
            int dx = random.nextInt(-RADIUS, RADIUS + 1);
            int dz = random.nextInt(-RADIUS, RADIUS + 1);
            if (dx * dx + dz * dz > RADIUS * RADIUS) continue;
            int x = player.getBlockX() + dx, z = player.getBlockZ() + dz;
            LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null) continue;
            int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (Math.abs(player.getBlockY() - y) > RADIUS) continue;
            BlockPos pos = new BlockPos(x, y, z);
            if (!chunk.getBlockState(pos).getFluidState().isEmpty() && freeze(level, pos)) return;
        }
    }

    static boolean freeze(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD || !IceAge.exodus(level.getServer())
                || level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) <= 0) return false;
        var chunk = ticking(level, pos.getX(), pos.getZ());
        return chunk != null && chunk.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) == pos.getY()
                && tryFreeze(level, chunk, pos);
    }

    private static LevelChunk ticking(ServerLevel level, int x, int z) {
        int cx = x >> 4, cz = z >> 4;
        var source = level.getChunkSource();
        if (!source.isPositionTicking(ChunkPos.asLong(cx, cz)) || (SABLE && Ships.plot(level, cx, cz))) return null;
        return source.getChunkNow(cx, cz);
    }

    // Reject unloaded boundaries before any neighbor, climate, light or block update lookup.
    private static boolean ready(ServerLevel level, BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        for (int cx = (x - 2) >> 4; cx <= (x + 2) >> 4; cx++) {
            for (int cz = (z - 2) >> 4; cz <= (z + 2) >> 4; cz++) {
                if (level.getChunkSource().getChunkNow(cx, cz) == null) return false;
            }
        }
        return true;
    }

    private static boolean tryFreeze(ServerLevel level, LevelChunk chunk, BlockPos pos) {
        BlockState state = chunk.getBlockState(pos);
        // Canonical default states only. This excludes flowing/falling variants, contained fluids,
        // bubble columns, river direction data, submerged plants and geothermal water.
        SeasonalIce ice;
        if (state == Blocks.WATER.defaultBlockState()) ice = SeasonalIce.FRESH;
        else if (state == TFCBlocks.SALT_WATER.get().defaultBlockState()) ice = SeasonalIce.SEA;
        else return false;
        var fluid = state.getFluidState();
        if (!fluid.isSource() || fluid.getValue(FlowingFluid.FALLING)) return false;
        BlockPos above = pos.above();
        if (!level.isInWorldBounds(above) || !level.getWorldBorder().isWithinBounds(pos)
                || !chunk.getBlockState(above).isAir() || !ready(level, pos) || !level.canSeeSky(above)
                || bright(level, pos) || !coast(level, pos, ice)) return false;

        BlockPos bed = pos.below();
        if (ice.salt) {
            // Every step must remain over the shallow shelf. A raft cannot seed an ocean-wide sheet.
            for (int depth = 1; depth < SEA_DEPTH && chunk.getBlockState(bed) == state; depth++) bed = bed.below();
            if (!solid(level, bed)) return false;
        } else if (chunk.getBlockState(bed) != state && !solid(level, bed)) return false;

        float temp = Climate.get(level).getInstantTemperature(level, pos);
        if (!(temp <= (ice.salt ? -18f : -6f))) return false;
        AABB clearance = new AABB(pos).inflate(3.0, 1.5, 3.0);
        if (!level.getEntities((Entity)null, clearance, entity -> entity.isAlive() && !entity.isSpectator()).isEmpty()
                || (SABLE && Ships.near(level, clearance))) return false;
        return level.setBlockAndUpdate(pos, ice.defaultBlockState());
    }

    private static boolean coast(ServerLevel level, BlockPos pos, SeasonalIce ice) {
        boolean edge = false;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos near = pos.relative(dir);
            BlockState state = level.getBlockState(near);
            if (state.is(TFCBlocks.SPRING_WATER.get()) || state.is(TFCBlocks.SPRING_WATER_BUBBLE_COLUMN.get())) return false;
            if (state.is(ice) || (solid(level, near) && solid(level, near.below())
                    && (level.getBlockState(near.above()).isAir() || solid(level, near.above())))) edge = true;
        }
        return edge;
    }

    private static boolean solid(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.canOcclude() && state.getFluidState().isEmpty() && !state.hasBlockEntity()
                && state.isCollisionShapeFullBlock(level, pos);
    }

    private static boolean bright(ServerLevel level, BlockPos pos) {
        return level.getBrightness(LightLayer.BLOCK, pos) >= BRIGHT
                || level.getBrightness(LightLayer.BLOCK, pos.above()) >= BRIGHT;
    }

    /** Random ticks also run for a retired world, but only our two blocks ever enter this path. */
    static boolean thaw(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return false;
        LevelChunk chunk = ticking(level, pos.getX(), pos.getZ());
        if (chunk == null || !(chunk.getBlockState(pos).getBlock() instanceof SeasonalIce ice) || !ready(level, pos))
            return false;
        if (IceAge.exodus(level.getServer()) && !bright(level, pos)
                && !(Climate.get(level).getInstantTemperature(level, pos) >= (ice.salt ? -4f : 2f))) return false;
        return level.setBlockAndUpdate(pos, ice.water());
    }

    // Keep optional Sable classes out of the main class's linkage on servers without the mod.
    private static final class Ships {
        static boolean plot(ServerLevel level, int cx, int cz) {
            return Sable.HELPER.isInPlotGrid(level, cx, cz);
        }

        static boolean near(ServerLevel level, AABB box) {
            return Sable.HELPER.getAllIntersecting(level, new BoundingBox3d(box)).iterator().hasNext();
        }
    }
}
