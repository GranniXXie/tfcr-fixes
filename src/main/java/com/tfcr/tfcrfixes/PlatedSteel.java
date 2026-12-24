package com.tfcr.tfcrfixes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Preserve the material used in a steel storage slot, including across chunk saves. */
public final class PlatedSteel {
    private static final ResourceLocation PLATED = ResourceLocation.parse("tfc:metal/block/steel");
    private static final ResourceLocation STORAGE = ResourceLocation.parse("immersiveengineering:storage_steel");
    private static final String FLAG = "tfcr_fixes:plated_steel_slot";

    private PlatedSteel() {}

    public static boolean isPlated(BlockState state) {
        return PLATED.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    public static void mark(BlockEntity part) {
        if (part != null) {
            part.getPersistentData().putBoolean(FLAG, true);
            part.setChanged();
        }
    }

    public static BlockState original(BlockEntity part, BlockState template) {
        if (part != null && template != null
            && STORAGE.equals(BuiltInRegistries.BLOCK.getKey(template.getBlock()))
            && part.getPersistentData().getBoolean(FLAG)) {
            return BuiltInRegistries.BLOCK.getOptional(PLATED)
                .map(block -> block.defaultBlockState()).orElse(template);
        }
        return template;
    }
}
