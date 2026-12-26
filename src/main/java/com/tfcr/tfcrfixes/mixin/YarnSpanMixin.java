package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blocks.StringBlock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = StringBlock.class, remap = false)
abstract class YarnSpanMixin {
    @Unique private static final String tfcr$SPAN =
        "Lcom/eerussianguy/firmalife/common/blocks/StringBlock;getHorizontalDistance(Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)I";

    // The first cell is paid for by BlockItem. Firmalife fills only the air beyond it.
    @Unique private static int tfcr$skipped(LevelReader level, BlockPos pos, Direction dir, int length) {
        int existing = 0;
        for (int i = 1; i < length; i++) {
            if (!level.getBlockState(pos.relative(dir, i)).isAir()) existing++;
        }
        return existing;
    }

    @WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE", target = tfcr$SPAN))
    private int tfcr$checkStock(StringBlock block, Direction dir, LevelReader world, BlockPos pos,
                                Operation<Integer> call, BlockPlaceContext ctx) {
        int length = call.call(block, dir, world, pos);
        if (length <= ctx.getItemInHand().getCount() || (ctx.getPlayer() != null && ctx.getPlayer().isCreative())) return length;
        return length - tfcr$skipped(world, pos, dir, length) <= ctx.getItemInHand().getCount() ? length : 0;
    }

    @WrapOperation(method = "setPlacedBy", at = @At(value = "INVOKE", target = tfcr$SPAN))
    private int tfcr$trackSpan(StringBlock block, Direction dir, LevelReader world, BlockPos pos,
                               Operation<Integer> call, @Share("existing") LocalIntRef existing) {
        int length = call.call(block, dir, world, pos);
        existing.set(tfcr$skipped(world, pos, dir, length));
        return length;
    }

    @ModifyExpressionValue(method = "setPlacedBy", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;getCount()I"))
    private int tfcr$includeExisting(int count, @Share("existing") LocalIntRef existing) {
        return count + existing.get();
    }

    @ModifyArg(method = "setPlacedBy", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), index = 0)
    private int tfcr$payForNew(int cost, @Share("existing") LocalIntRef existing) {
        return cost - existing.get();
    }
}
