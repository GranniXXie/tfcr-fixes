package tfcr.leaf.mixin;

import net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only the Sodium terrain pass. No world mutation, entity renderers or biome tint hooks. */
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
abstract class LeafRendererMixin extends AbstractBlockRenderContext {
    @Inject(method = "renderModel(Lnet/minecraft/client/resources/model/BakedModel;"
            + "Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)V",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1, remap = false)
    private void tfcrLeaf$skipEnclosed(BakedModel model, BlockState state, BlockPos pos,
                                      BlockPos origin, CallbackInfo callback) {
        // The old 'leaves' substring also matches unrelated blocks. Only vanilla leaf
        // models can take this shortcut. Leave TFC fruit, custom geometry and fluids alone.
        if (state.getBlock().getClass() != LeavesBlock.class || model.getClass() != SimpleBakedModel.class
                || !state.is(BlockTags.LEAVES)
                || state.hasBlockEntity() || !state.getFluidState().isEmpty() || level == null) return;
        // A transparent neighbour may expose the model through its holes, even when
        // it is another leaf. Sodium continues to decide individual faces in that case.
        BlockPos.MutableBlockPos neighbour = new BlockPos.MutableBlockPos();
        for (Direction side : Direction.values()) {
            neighbour.setWithOffset(pos, side);
            if (!level.getBlockState(neighbour).isSolidRender(level, neighbour)) return;
        }
        callback.cancel();
    }
}
