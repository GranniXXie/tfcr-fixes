package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.plot.EmbeddedPlotLevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** SableCollisionDamage 1.0.8 tries the contact point against every nearby plot.
 * Looking up a missed candidate through Level#getBlockState can request a new
 * terrain chunk in the physics callback. A plot already owns all of its chunks. */
@Pseudo
@Mixin(targets = "com.sable.collision_damage.SablePreSolverDamage", remap = false)
public abstract class ImpactLookupMixin {
    @WrapOperation(method = "resolveShipTarget", at = @At(value = "INVOKE",
            target = "Ldev/ryanhcode/sable/sublevel/plot/EmbeddedPlotLevelAccessor;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState tfcr$plotContact(EmbeddedPlotLevelAccessor accessor, BlockPos contact,
            Operation<BlockState> original, @Local ServerSubLevel candidate) {
        var plot = candidate.getPlot();
        if (candidate.isRemoved()) return Blocks.AIR.defaultBlockState();
        BlockPos absolute = contact.offset(plot.getCenterBlock());
        var chunk = plot.getChunk(plot.toLocal(new ChunkPos(absolute)));
        return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(absolute);
    }

    @WrapOperation(method = "resolveCollisionTarget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState tfcr$worldContact(ServerLevel level, BlockPos pos, Operation<BlockState> original) {
        if (!level.getServer().isSameThread() || level.isOutsideBuildHeight(pos)) return Blocks.AIR.defaultBlockState();
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(pos);
    }
}
