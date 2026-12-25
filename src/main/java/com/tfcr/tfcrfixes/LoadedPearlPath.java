package com.tfcr.tfcrfixes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** IE screens pearls against a single full block. Visit each voxel on the actual
 * segment once. Never generate a chunk to decide a teleport, or let an unknown
 * stretch silently count as clear. */
public final class LoadedPearlPath {
    private static final ResourceLocation LEADED = ResourceLocation.parse("immersiveengineering:concrete_leaded");
    public enum Result { CLEAR, LEAD, UNAVAILABLE }

    private LoadedPearlPath() {}

    public static Result check(ServerLevel level, Vec3 eye, Vec3 target) {
        if (!level.getServer().isSameThread() || !valid(eye) || !valid(target)) return Result.UNAVAILABLE;
        Block shield = BuiltInRegistries.BLOCK.getOptional(LEADED).orElse(null);
        if (shield == null) return Result.UNAVAILABLE;
        // A player may have moved since throwing, including thousands of blocks vertically.
        // Clip empty sky and void, retaining the true slope of the segment in build height.
        double dy = target.y - eye.y;
        double bottom = level.getMinBuildHeight(), top = level.getMaxBuildHeight();
        if (Math.min(eye.y, target.y) >= top || Math.max(eye.y, target.y) < bottom)
            return Result.CLEAR;
        Vec3 from = eye, to = target;
        if (dy != 0) {
            double a = (bottom - eye.y) / dy, b = (top - eye.y) / dy;
            double first = Math.max(0, Math.min(a, b)), last = Math.min(1, Math.max(a, b));
            if (first > 0) from = eye.lerp(target, first);
            if (last < 1) to = eye.lerp(target, last);
        }
        Walk path = new Walk(level, shield);
        if (from.equals(to)) {
            Result here = path.inspect(BlockPos.containing(from));
            return here == null ? Result.CLEAR : here;
        }
        return BlockGetter.traverseBlocks(from, to, path, Walk::inspect, unused -> Result.CLEAR);
    }

    private static boolean valid(Vec3 point) {
        return Math.abs(point.x) < 30_000_000 && Math.abs(point.z) < 30_000_000
                && Math.abs(point.y) <= 20_000_000;
    }

    private static final class Walk {
        private final ServerLevel level;
        private final Block shield;
        private LevelChunk current;

        Walk(ServerLevel level, Block shield) {
            this.level = level;
            this.shield = shield;
        }

        Result inspect(BlockPos pos) {
            int x = pos.getX() >> 4, z = pos.getZ() >> 4;
            if (current == null || current.getPos().x != x || current.getPos().z != z) {
                current = level.getChunkSource().getChunkNow(x, z);
                if (current == null) return Result.UNAVAILABLE;
            }
            return current.getBlockState(pos).is(shield) ? Result.LEAD : null;
        }
    }
}
