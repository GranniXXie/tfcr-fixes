package org.tfcr.whistle;

import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import net.dries007.tfc.common.entities.livestock.horse.TFCHorse;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

final class HorseSafety {
    private static final boolean SABLE = ModList.get().isLoaded("sable");
    private static final boolean CLAIMS = ModList.get().isLoaded("ftbchunks");

    private HorseSafety() {}

    static boolean onShip(Entity entity) {
        if (!SABLE) return false;
        return ShipCheck.blocked(entity);
    }

    static boolean permitted(ServerPlayer caller, BlockPos pos) {
        return !CLAIMS || ClaimCheck.permitted(caller, pos);
    }

    private static final class ShipCheck {
        static boolean blocked(Entity entity) {
            if (!(entity instanceof EntityMovementExtension ext)) return true;
            // Sable retains the last ship ID after stepping onto land.
            return ext.sable$getTrackingSubLevel() != null
                || (entity.tickCount < 3 && ext.sable$getLastTrackingSubLevelID() != null);
        }
    }

    private static final class ClaimCheck {
        static boolean permitted(ServerPlayer player, BlockPos pos) {
            var api = FTBChunksAPI.api();
            if (!api.isManagerLoaded()) return false;
            var claim = api.getManager().getChunk(new ChunkDimPos(player.level(), pos));
            if (claim == null) return true;
            var team = claim.getTeamData().getTeam();
            return player.getUUID().equals(team.getOwner()) || team.getMembers().contains(player.getUUID());
        }
    }

    static boolean approach(ServerPlayer player, TFCHorse horse) {
        if (horse.distanceToSqr(player) <= 9) return true;
        ServerLevel level = player.serverLevel();
        if (!level.isPositionEntityTicking(horse.blockPosition())) return false;
        int range = (int) Math.ceil(horse.distanceTo(player)) + 3;
        int margin = range + 9;
        BlockPos from = horse.blockPosition();
        // Vanilla's path region reads the bounding square, even for a straight path.
        if (!level.hasChunksAt(from.getX() - margin, from.getZ() - margin,
                from.getX() + margin, from.getZ() + margin)) return false;
        var nav = horse.getNavigation();
        Path path = nav.createPath(player.blockPosition(), 2, range);
        if (path == null || !path.canReach()) return false;
        // Vanilla keeps the old cursor on equal routes. A finished cursor rejects an otherwise fresh recall.
        Path previous = nav.getPath();
        if (previous != null && previous.isDone() && !path.isDone()
                && path.getTarget().equals(previous.getTarget()) && path.sameAs(previous)) {
            nav.stop();
        }
        if (!nav.moveTo(path, 1.25)) return false;
        RecallGuard.begin(player, horse);
        return true;
    }

    static Vec3 landing(ServerPlayer player, TFCHorse horse) {
        if (player.isInFluidType() || player.isFallFlying() || player.isInWall()) return null;
        for (int dy : new int[]{0, 1, -1}) {
            for (int radius = 3; radius <= 5; radius++) {
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                        BlockPos pos = player.blockPosition().offset(x, dy, z);
                        if (clear(player, horse, pos)) return Vec3.atBottomCenterOf(pos);
                    }
                }
            }
        }
        return null;
    }

    private static boolean clear(ServerPlayer player, TFCHorse horse, BlockPos pos) {
        ServerLevel world = player.serverLevel();
        Vec3 feet = Vec3.atBottomCenterOf(pos);
        AABB box = horse.getBoundingBox().move(feet.subtract(horse.position()));
        BlockPos low = pos.offset(-1, -1, -1);
        BlockPos high = pos.offset(1, 2, 1);
        if (world.isOutsideBuildHeight(low) || world.isOutsideBuildHeight(high)
                || !world.getWorldBorder().isWithinBounds(low) || !world.getWorldBorder().isWithinBounds(high)
                || !world.isPositionEntityTicking(pos) || !world.hasChunksAt(low, high)
                || !world.getWorldBorder().isWithinBounds(box)) return false;
        for (BlockPos cell : BlockPos.betweenClosed(low, high)) {
            BlockState block = world.getBlockState(cell);
            if (cell.getY() < pos.getY()) {
                if (!block.isCollisionShapeFullBlock(world, cell) || !block.getFluidState().isEmpty()
                        || block.hasBlockEntity() || block.is(Blocks.MAGMA_BLOCK) || block.is(Blocks.CACTUS)
                        || block.is(Blocks.CAMPFIRE) || block.is(Blocks.SOUL_CAMPFIRE) || block.is(Blocks.TNT)
                        || !permitted(player, cell)) return false;
            } else if (!block.isAir() || !block.getFluidState().isEmpty()) {
                return false;
            }
        }
        return world.noCollision(horse, box) && world.getEntities(horse, box.inflate(0.2)).isEmpty();
    }
}
