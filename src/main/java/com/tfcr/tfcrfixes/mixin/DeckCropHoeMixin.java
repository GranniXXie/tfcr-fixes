package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tfcr.tfcrfixes.client.DeckHoeClimate;
import net.dries007.tfc.common.blocks.soil.FarmlandBlock;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = FarmlandBlock.class, remap = false)
public abstract class DeckCropHoeMixin {
    @Unique private static final String TFCR_HOE = "getHydrationTooltip(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/dries007/tfc/util/climate/ClimateRange;Z)Lnet/minecraft/network/chat/Component;";

    // Use the same sample for both the regional data and the cell within that region.
    // Never change the position used for substrate, water search or block entity reads.
    @WrapOperation(method = TFCR_HOE, at = @At(value = "INVOKE", target =
            "Lnet/dries007/tfc/world/chunkdata/ChunkData;get(Lnet/minecraft/world/level/LevelReader;"
            + "Lnet/minecraft/core/BlockPos;)Lnet/dries007/tfc/world/chunkdata/ChunkData;"), require = 1, allow = 1)
    private static ChunkData tfcr$sample(LevelReader reader, BlockPos pos, Operation<ChunkData> original,
            @Share("deckHoe") LocalRef<BlockPos> ref) {
        BlockPos physical = DeckHoeClimate.position(reader, pos, false);
        ref.set(physical);
        return original.call(reader, physical);
    }

    @WrapOperation(method = TFCR_HOE, at = @At(value = "INVOKE", target =
            "Lnet/dries007/tfc/common/blocks/soil/FarmlandBlock;getInstantRainHydration("
            + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I"), require = 1, allow = 1)
    private static int tfcr$current(Level level, BlockPos pos, Operation<Integer> original,
            @Share("deckHoe") LocalRef<BlockPos> ref) {
        return original.call(level, ref.get() == null ? pos : ref.get());
    }

    @WrapOperation(method = TFCR_HOE, at = @At(value = "INVOKE", target =
            "Lnet/dries007/tfc/world/chunkdata/ChunkData;getMinRainfallHydration(Lnet/minecraft/core/BlockPos;)F"),
            require = 1, allow = 1)
    private static float tfcr$min(ChunkData data, BlockPos pos, Operation<Float> original,
            @Share("deckHoe") LocalRef<BlockPos> ref) {
        return original.call(data, ref.get() == null ? pos : ref.get());
    }

    @WrapOperation(method = TFCR_HOE, at = @At(value = "INVOKE", target =
            "Lnet/dries007/tfc/world/chunkdata/ChunkData;getMaxRainfallHydration(Lnet/minecraft/core/BlockPos;)F"),
            require = 1, allow = 1)
    private static float tfcr$max(ChunkData data, BlockPos pos, Operation<Float> original,
            @Share("deckHoe") LocalRef<BlockPos> ref) {
        return original.call(data, ref.get() == null ? pos : ref.get());
    }

    @ModifyArg(method = "getInstantTemperatureTooltip(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/dries007/tfc/util/climate/ClimateRange;Z)Lnet/minecraft/network/chat/Component;",
            at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/climate/Climate;getInstantTemperature("
            + "Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)F"), index = 1, require = 1, allow = 1)
    private static BlockPos tfcr$ambient(Level level, BlockPos pos) {
        return DeckHoeClimate.position(level, pos, true);
    }
}
