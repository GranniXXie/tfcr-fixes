package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tfcr.expeditions.IceFloor;
import com.yukimods.firmalifehardcore.util.CellarDetector;
import com.yukimods.firmalifehardcore.util.CellarSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reuse the detector's loaded wall states. No scans on player or container ticks. */
@Mixin(value = CellarDetector.class, remap = false)
public abstract class ColdStoreDetectorMixin {
    @Inject(method = "calculateThermal", at = @At("HEAD"))
    private static void tfcr$resetTiles(Level level, CellarSpace room, CallbackInfo ci) {
        ((IceFloor) room).tfcr$resetFloor();
    }

    @WrapOperation(method = "calculateThermal", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState tfcr$readTile(Level level, BlockPos pos, Operation<BlockState> read,
                                            @Local(argsOnly = true) CellarSpace room) {
        BlockState state = read.call(level, pos);
        BlockPos inside = pos.above();
        if (room.interiorPositions.contains(inside) || room.obstaclePositions.contains(inside)
                || room.cellarReceiverPositions.contains(inside) || room.greenhouseReceiverPositions.contains(inside)) {
            ((IceFloor) room).tfcr$floorTile(state.is(Blocks.BLUE_ICE));
        }
        return state;
    }
}
