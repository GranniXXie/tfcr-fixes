package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.tfcrfixes.PlatedSteel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** IE 12.4.2 shares this placement path with the Advanced TFC Tech machines. */
@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.blocks.multiblocks.IETemplateMultiblock", remap = false)
public abstract class SteelAssemblyMixin {
    @WrapOperation(method = "replaceStructureBlock", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean tfcr$recordPlating(Level level, BlockPos pos, BlockState part, int flags, Operation<Boolean> operation) {
        boolean plated = !level.isClientSide && PlatedSteel.isPlated(level.getBlockState(pos));
        boolean changed = operation.call(level, pos, part, flags);
        if (plated && changed) PlatedSteel.mark(level.getBlockEntity(pos));
        return changed;
    }

    @WrapOperation(method = "disassemble", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean tfcr$restorePlating(Level level, BlockPos pos, BlockState template, Operation<Boolean> operation) {
        return operation.call(level, pos, PlatedSteel.original(level.getBlockEntity(pos), template));
    }
}
