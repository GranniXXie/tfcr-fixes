package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Simulated transfers Create glue on ordinary assembly and disassembly. Sable's
 * heat-map split bypasses that path. Translate only whole glue entities left in
 * the parent's grid, once the child has been created and has real blocks.
 */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.plot.heat.SubLevelHeatMapManager", remap = false, priority = 900)
public abstract class SplitGlueMixin {
    @Shadow @Final private ServerSubLevel subLevel;

    @WrapOperation(method = "split", at = @At(value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/SubLevelAssemblyHelper;assembleBlocks(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/lang/Iterable;Ldev/ryanhcode/sable/companion/math/BoundingBox3ic;)Ldev/ryanhcode/sable/sublevel/ServerSubLevel;"))
    private ServerSubLevel tfcr$carryGlue(ServerLevel level, BlockPos anchor, Iterable<BlockPos> blocks,
            BoundingBox3ic bounds, Operation<ServerSubLevel> original) {
        ServerSubLevel child = original.call(level, anchor, blocks, bounds);
        if (child == null || child == subLevel || child.isRemoved() || subLevel.isRemoved()
                || child.getSelfMassTracker().getCenterOfMass() == null || child.getSelfMassTracker().getMass() <= 0) {
            return child;
        }

        BlockPos delta = child.getPlot().getCenterBlock().subtract(anchor);
        AABB region = bounds.toAABB();
        for (Entity entity : level.getEntitiesOfClass(Entity.class, region)) {
            if (entity.isRemoved() || !"create:super_glue".equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString())) continue;
            if (!tfcr$belongsToChild(entity.getBoundingBox(), region, subLevel.getPlot(), child.getPlot(), delta)) continue;

            // SuperGlueEntity.setPos translates its bounds too. Keep its UUID,
            // and force the next tracking update despite its long send interval.
            entity.setPos(entity.getX() + delta.getX(), entity.getY() + delta.getY(), entity.getZ() + delta.getZ());
            entity.hasImpulse = true;
        }
        return child;
    }

    @Unique
    private static boolean tfcr$belongsToChild(AABB box, AABB region, LevelPlot parent, LevelPlot child, BlockPos delta) {
        if (box.minX < region.minX || box.minY < region.minY || box.minZ < region.minZ
                || box.maxX > region.maxX || box.maxY > region.maxY || box.maxZ > region.maxZ) return false;
        if (box.minX != Math.rint(box.minX) || box.minY != Math.rint(box.minY) || box.minZ != Math.rint(box.minZ)
                || box.maxX != Math.rint(box.maxX) || box.maxY != Math.rint(box.maxY) || box.maxZ != Math.rint(box.maxZ)) return false;
        // Bound the work even for malformed saves. Never generate or load a
        // missing chunk, partition a shared patch, or create a second entity.
        if (box.getXsize() < 1 || box.getYsize() < 1 || box.getZsize() < 1
                || box.getXsize() * box.getYsize() * box.getZsize() > 4096) return false;
        int moved = 0;
        BlockPos first = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos last = BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1);
        for (BlockPos old : BlockPos.betweenClosed(first, last)) {
            LevelChunk from = parent.getChunk(parent.toLocal(new ChunkPos(old)));
            if (from == null || !from.getBlockState(old).isAir()) return false;
            BlockPos next = old.offset(delta);
            LevelChunk to = child.getChunk(child.toLocal(new ChunkPos(next)));
            if (to == null) return false;
            if (!to.getBlockState(next).isAir()) moved++;
        }
        return moved >= 2;
    }
}
