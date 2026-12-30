package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Functional Storage 1.5.8 syncs fluid amounts but does not dirty the drawer's chunk. */
@Pseudo
@Mixin(targets = "com.buuz135.functionalstorage.block.tile.FluidDrawerTile$1", remap = false)
public abstract class FluidDrawerSaveMixin {
    @WrapOperation(method = "onChange()V", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Lcom/buuz135/functionalstorage/block/tile/FluidDrawerTile;updateComparatorOutput()V"))
    private void tfcr$saveFluid(@Coerce Object owner, Operation<Void> comparator) {
        if (owner instanceof BlockEntity drawer && drawer.getLevel() instanceof ServerLevel level && !drawer.isRemoved()) {
            // The original call already notifies comparators. Never request a neighboring chunk.
            var pos = drawer.getBlockPos();
            var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk != null) chunk.setUnsaved(true);
        }
        comparator.call(owner);
    }
}
