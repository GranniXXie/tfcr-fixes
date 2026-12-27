package com.tfcr.tfcrfixes;

import net.dries007.tfc.common.blockentities.PileBlockEntity;
import net.dries007.tfc.common.blocks.SnowPileBlock;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Only simple, dry, single-block TFC small ores. Never manufacture a replacement ItemStack. */
record BuriedOre(PileBlockEntity pile, BlockState inside) {
    static BuriedOre read(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.is(TFCBlocks.SNOW_PILE.get()) || !(level.getBlockEntity(pos) instanceof PileBlockEntity pile)
                || pile.isRemoved() || pile.getAboveState() != null || !level.isEmptyBlock(pos.above())) return null;
        BlockState inside = pile.getInternalState();
        if (inside == null || inside.hasBlockEntity() || !inside.getFluidState().isEmpty()) return null;
        for (var ore : TFCBlocks.SMALL_ORES.values()) {
            if (inside == ore.get().defaultBlockState() && inside.canSurvive(level, pos))
                return new BuriedOre(pile, inside);
        }
        return null;
    }

    boolean stillPresent(ServerLevel level, BlockPos pos) {
        return !pile.isRemoved() && level.getBlockEntity(pos) == pile && pile.getInternalState() == inside
                && pile.getAboveState() == null && level.isEmptyBlock(pos.above()) && inside.canSurvive(level, pos);
    }

    void uncover(ServerLevel level, BlockPos pos, BlockState snow) {
        // Vanilla heat removes every layer in one tick. Select TFC's final-layer branch once,
        // without placing temporary snow or calling player destruction, loot, or a retry.
        SnowPileBlock.removePileOrSnow(level, pos, snow.setValue(SnowLayerBlock.LAYERS, 1), pile);
    }
}
