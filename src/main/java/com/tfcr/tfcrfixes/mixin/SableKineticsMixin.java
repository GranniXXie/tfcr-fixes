package com.tfcr.tfcrfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sable Fix suppresses the shape pass to prevent attached blocks dropping twice.
 * Create uses its own indirect shape callback to forget the old source and network
 * after loading moved block data. Restore just that callback at the end of the
 * destination notify pass, with all blocks in place and no neighbour traversal.
 */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.api.SubLevelAssemblyHelper", remap = false)
public abstract class SableKineticsMixin {
    @Inject(method = "markAndNotifyBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;onBlockStateChange(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private static void tfcr$restoreKineticUpdate(Level level, BlockPos pos, LevelChunk chunk,
            BlockState previous, BlockState moved, int flags, int depth, CallbackInfo ci) {
        if ((flags & Block.UPDATE_KNOWN_SHAPE) != 0 && depth > 0 && !level.isClientSide()
                && moved.getBlock() instanceof KineticShapeAccess kinetic) {
            kinetic.tfcr$resetMovedKinetics(moved, level, pos, Block.UPDATE_CLIENTS, 0);
        }
    }
}
