package com.tfcr.tfcrfixes.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.PotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PotBlock.class, remap = false)
abstract class WokInteractionMixin {
    // After withdrawal and serving, before spending spatula durability or
    // inserting more ingredients. Do not report a successful product pickup.
    @Inject(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/api/blockentity/IPot;hasHeatSource(Lnet/minecraft/world/level/Level;)Z"),
        cancellable = true, require = 1, allow = 1)
    private void tfcr$rejectSpoiledBatch(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                         Player player, InteractionHand hand, BlockHitResult hit,
                                         CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (level.getBlockEntity(pos) instanceof PotBlockEntity pot
            && pot.getStatus() == 0 && pot.getCurrentTick() == -1) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("tfc.tooltip.food_rotten"), true);
            cir.setReturnValue(ItemInteractionResult.FAIL);
        }
    }
}
