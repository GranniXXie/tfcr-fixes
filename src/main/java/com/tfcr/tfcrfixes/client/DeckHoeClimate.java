package com.tfcr.tfcrfixes.client;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.dries007.tfc.common.blocks.crop.DeadCropBlock;
import net.dries007.tfc.common.blocks.crop.ICropBlock;
import net.dries007.tfc.common.blocks.soil.FarmlandBlock;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.phys.Vec3;

/** Client hoe overlay only. Use the logical pose for a simulation reading and
 * fall back during client chunk sync. Never ask a worker to read a plot. */
public final class DeckHoeClimate {
    private DeckHoeClimate() {}

    public static BlockPos position(LevelReader reader, BlockPos pos, boolean crop) {
        if (!(reader instanceof ClientLevel level) || level.dimension() != Level.OVERWORLD) return pos;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || !mc.isSameThread() || mc.level != level) return pos;
        if (!(Sable.HELPER.getContaining(level, pos) instanceof ClientSubLevel ship)
                || ship.isRemoved() || ship.getLevel() != level) return pos;
        var plot = ship.getPlot();
        var chunk = plot.getChunk(plot.toLocal(new ChunkPos(pos)));
        if (chunk == null) return pos;
        if (crop) {
            var block = chunk.getBlockState(pos).getBlock();
            if (!(block instanceof ICropBlock || block instanceof DeadCropBlock)) return pos;
        }
        if (!(chunk.getBlockState(crop ? pos.below() : pos).getBlock() instanceof FarmlandBlock)) return pos;
        Vec3 point = ship.logicalPose().transformPosition(Vec3.atCenterOf(pos));
        if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) return pos;
        BlockPos target = BlockPos.containing(point);
        int x = target.getX() >> 4, z = target.getZ() >> 4;
        if (!Level.isInSpawnableBounds(target) || Sable.HELPER.isInPlotGrid(level, x, z)) return pos;
        var world = level.getChunkSource().getChunkNow(x, z);
        if (world == null || world instanceof EmptyLevelChunk || world.getLevel() != level
                || world.getPos().x != x || world.getPos().z != z) return pos;
        var status = ChunkData.get(world).status();
        return status == ChunkData.Status.CLIENT || status == ChunkData.Status.FULL ? target : pos;
    }
}
