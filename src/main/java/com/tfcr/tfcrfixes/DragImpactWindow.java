package com.tfcr.tfcrfixes;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** State lives on the actual Sable system. There is no cross-level or post-release grace period. */
public interface DragImpactWindow {
    interface Grip {
        boolean tfcr$holds(ServerSubLevel ship);
    }

    void tfcr$addGrip(Grip grip);
    boolean tfcr$solvingDrag();
    boolean tfcr$hasGrip(ServerSubLevel ship);

    static boolean protects(BlockPos first, BlockPos other) {
        var system = SubLevelPhysicsSystem.currentlySteppingSystem;
        if (first == null || other == null || !(system instanceof DragImpactWindow window)) return false;
        var level = system.getLevel();
        if (!level.getServer().isSameThread() || !window.tfcr$solvingDrag()) return false;

        // The resolver may use world reads even for a plot. Match the two raw cells instead.
        var container = SubLevelContainer.getContainer(level);
        if (container == null || level.isOutsideBuildHeight(first) || level.isOutsideBuildHeight(other)) return false;
        boolean firstInGrid = container.inBounds(first);
        boolean otherInGrid = container.inBounds(other);
        if (!firstInGrid && !otherInGrid) return false;

        var ship = loadedShip(level, firstInGrid ? first : other);
        if (ship == null) return false;
        BlockPos peer = firstInGrid ? other : first;
        if (firstInGrid && otherInGrid) {
            // The same pair is reported in both directions. Never extend a grip to a third contact.
            var second = loadedShip(level, peer);
            return second != null && second != ship && (window.tfcr$hasGrip(ship) || window.tfcr$hasGrip(second));
        }

        if (!window.tfcr$hasGrip(ship)) return false;
        var terrain = level.getChunkSource().getChunkNow(peer.getX() >> 4, peer.getZ() >> 4);
        return terrain != null && !terrain.getBlockState(peer).isAir();
    }

    // Only inspect loaded cells. Never request chunks, match a nearby AABB or re-enter Rapier.
    private static ServerSubLevel loadedShip(ServerLevel level, BlockPos pos) {
        if (!(Sable.HELPER.getContaining(level, (Vec3i) pos) instanceof ServerSubLevel ship)
                || ship.getLevel() != level || ship.isRemoved()) return null;
        var plot = ship.getPlot();
        var hull = plot.getChunk(plot.toLocal(new ChunkPos(pos)));
        return hull == null || hull.getBlockState(pos).isAir() ? null : ship;
    }
}
