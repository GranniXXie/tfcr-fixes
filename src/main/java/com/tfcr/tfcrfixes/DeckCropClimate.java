package com.tfcr.tfcrfixes;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.dries007.tfc.common.blocks.crop.DeadCropBlock;
import net.dries007.tfc.common.blocks.crop.ICropBlock;
import net.dries007.tfc.common.blocks.soil.FarmlandBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** TFC stores farmland in a Sable plot but the soil follows the climate at the vessel.
 * Project only a climate sample. Water, substrate, crop entities and greenhouse queries
 * stay on the plot. Never request a chunk in order to resolve a sample. */
public final class DeckCropClimate {
    public enum Sample { SOIL, CROP, PRECIPITATION }

    private DeckCropClimate() {}

    public static BlockPos position(LevelReader reader, BlockPos pos, Sample sample) {
        if (!(reader instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || !level.getServer().isSameThread() || level.getServer().overworld() != level) return pos;
        if (!(Sable.HELPER.getContaining(level, pos) instanceof ServerSubLevel ship)
                || ship.isRemoved() || ship.getLevel() != level) return pos;

        var plot = ship.getPlot();
        LevelChunk chunk = plot.getChunk(plot.toLocal(new ChunkPos(pos)));
        if (chunk == null || !applies(chunk, pos, sample)) return pos;

        Vec3 point = ship.logicalPose().transformPosition(Vec3.atCenterOf(pos));
        if (!Double.isFinite(point.x) || !Double.isFinite(point.y) || !Double.isFinite(point.z)) return pos;
        BlockPos target = BlockPos.containing(point);
        int x = target.getX() >> 4, z = target.getZ() >> 4;
        if (!Level.isInSpawnableBounds(target) || Sable.HELPER.isInPlotGrid(level, x, z)) return pos;
        LevelChunk world = level.getChunkSource().getChunkNow(x, z);
        if (world == null || world instanceof EmptyLevelChunk || world.getLevel() != level
                || world.getPos().x != x || world.getPos().z != z) return pos;
        return target;
    }

    private static boolean applies(LevelChunk chunk, BlockPos pos, Sample sample) {
        var state = chunk.getBlockState(pos);
        if (state.getBlock() instanceof FarmlandBlock) return sample != Sample.CROP;
        if (sample == Sample.SOIL) return false;
        if (crop(state.getBlock()) && chunk.getBlockState(pos.below()).getBlock() instanceof FarmlandBlock)
            return true;
        // The weather query can refer to the exposed air immediately above a crop.
        return sample == Sample.PRECIPITATION && state.isAir()
                && crop(chunk.getBlockState(pos.below()).getBlock())
                && chunk.getBlockState(pos.below(2)).getBlock() instanceof FarmlandBlock;
    }

    private static boolean crop(Block block) {
        return block instanceof ICropBlock || block instanceof DeadCropBlock;
    }
}
