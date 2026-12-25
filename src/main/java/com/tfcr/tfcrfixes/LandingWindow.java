package com.tfcr.tfcrfixes;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Check an Eratosthenes landing before it dismounts the first passenger.
 * The upstream mod still owns the projection and the actual crossing.
 */
public final class LandingWindow {
    private LandingWindow() {}

    // A short-lived ticket makes the centre and its one-chunk margin available
    // without a blocking getChunk call. Unloaded destinations get retried by
    // the vanilla-paced Eratosthenes event on a later tick.
    private static final TicketType<Integer> LOOKAHEAD =
        TicketType.create("tfcr_meridian", Integer::compareTo, 100);
    private static final Map<ServerPlayer, Integer> NEXT = new WeakHashMap<>();
    private static final double EDGE = 1.0E-5;

    public static boolean ready(ServerPlayer player, double x, double z, boolean together) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || player.isSpectator()) return true;
        Entity root = player.getRootVehicle();
        if (!together && root != player) return blocked(player);
        double dx = x - player.getX();
        double dz = z - player.getZ();
        if (Math.abs(dx) + Math.abs(dz) < EDGE) return true;

        AABB group = root.getBoundingBox();
        for (Entity rider : root.getIndirectPassengers()) group = group.minmax(rider.getBoundingBox());
        if (group.getXsize() > 14 || group.getZsize() > 14 || group.getYsize() > 16) return blocked(player);
        AABB target = group.move(dx, 0, dz).inflate(1, 0, 1);
        var chunks = level.getChunkSource();
        int left = Mth.floor(target.minX) >> 4, right = Mth.floor(target.maxX) >> 4;
        int top = Mth.floor(target.minZ) >> 4, bottom = Mth.floor(target.maxZ) >> 4;
        for (int cx = left; cx <= right; cx++) for (int cz = top; cz <= bottom; cz++) {
            if (chunks.getChunkNow(cx, cz) != null) continue;
            if (player.tickCount >= NEXT.getOrDefault(player, 0)) {
                ChunkPos centre = new ChunkPos(BlockPos.containing(target.getCenter()));
                chunks.addRegionTicket(LOOKAHEAD, centre, 1, player.getId());
                NEXT.put(player, player.tickCount + 36);
            }
            TravelSafety.notice(player, "waiting");
            return false;
        }
        NEXT.remove(player);
        if (!clear(level, root, dx, dz)) return blocked(player);
        for (Entity rider : root.getIndirectPassengers()) {
            if (!clear(level, rider, dx, dz)) return blocked(player);
        }
        return true;
    }

    private static boolean clear(ServerLevel level, Entity entity, double dx, double dz) {
        AABB box = entity.getBoundingBox().move(dx, 0, dz).deflate(EDGE);
        // Seated feet can extend below the hull. Its full collision check
        // already covers that footprint, even on a solid landing.
        Entity vehicle = entity.getRootVehicle();
        if (vehicle != entity && vehicle instanceof net.minecraft.world.entity.vehicle.Boat) {
            AABB hull = vehicle.getBoundingBox().move(dx, 0, dz);
            if (box.minY < hull.minY && box.maxY > hull.minY && box.minX >= hull.minX
                    && box.maxX <= hull.maxX && box.minZ >= hull.minZ && box.maxZ <= hull.maxZ) {
                box = box.setMinY(hull.minY + EDGE);
            }
        }
        if (!level.getWorldBorder().isWithinBounds(box)) return false;
        if (level.getBlockCollisions(entity, box).iterator().hasNext()) return false;
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(box.minX, box.minY - 0.1, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (hazard(level.getBlockState(pos))) return false;
        }
        if (entity instanceof ServerPlayer p) {
            BlockPos eyes = BlockPos.containing(p.getX() + dx, p.getEyeY(), p.getZ() + dz);
            if (!p.isUnderWater() && !level.getFluidState(eyes).isEmpty()) return false;
            if (p.onGround() && !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying()) {
                BlockPos feet = BlockPos.containing(p.getX() + dx, p.getY() + EDGE, p.getZ() + dz);
                for (int i = 0; i <= 3; i++) {
                    BlockPos at = feet.below(i);
                    BlockState state = level.getBlockState(at);
                    if (hazard(state)) return false;
                    if (state.getFluidState().is(FluidTags.WATER)
                            || !state.getCollisionShape(level, at).isEmpty()) return true;
                }
                return false;
            }
        }
        return true;
    }

    private static boolean hazard(BlockState state) {
        return state.getFluidState().is(FluidTags.LAVA) || state.is(BlockTags.FIRE)
            || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.CAMPFIRE)
            || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.POWDER_SNOW);
    }

    private static boolean blocked(ServerPlayer p) {
        TravelSafety.notice(p, "blocked");
        return false;
    }
}
