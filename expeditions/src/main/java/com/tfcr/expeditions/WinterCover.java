package com.tfcr.expeditions;

import net.dries007.tfc.util.climate.Climate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A minimum visual coverage for late winter. Never update ES snow status or place blocks. */
public final class WinterCover {
    private static int minimum(Level level) {
        int phase = WinterTints.stage();
        if (phase < 3 || level == null || level != Minecraft.getInstance().level
                || level.dimension() != Level.OVERWORLD) return 0;
        return floor(phase);
    }

    static int floor(int phase) {
        return switch (phase) {
            case 3 -> 30;
            case 4 -> 70;
            case 5 -> 100;
            default -> 0;
        };
    }

    static boolean cold(float degrees) {
        return degrees <= -4f && Float.isFinite(degrees);
    }

    public static boolean near(boolean snowy, Level level, BlockState state, BlockPos pos) {
        if (snowy) return true;
        int cover = minimum(level);
        if (cover == 0 || !state.getFluidState().isEmpty()
                || (cover < 100 && Math.abs(state.getSeed(pos) % 100L) >= cover)) return false;
        // Use only a loaded client column. TFC's instant reading already includes IceAge.
        if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) return false;
        return cold(Climate.getInstantTemperature(level, pos));
    }

    public static int distant(int depth, Level level, float degrees) {
        if (depth >= 100 || !cold(degrees)) return depth;
        return Math.max(depth, minimum(level));
    }

    private WinterCover() {}
}
