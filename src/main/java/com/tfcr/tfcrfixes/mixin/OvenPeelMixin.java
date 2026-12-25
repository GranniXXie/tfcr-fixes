package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.FLHelpers;
import com.eerussianguy.firmalife.common.blockentities.OvenTopBlockEntity;
import com.eerussianguy.firmalife.common.blocks.oven.OvenTopBlock;
import com.eerussianguy.firmalife.common.items.FLFoodTraits;
import com.eerussianguy.firmalife.common.recipes.WrappedHeatingRecipe;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Firmalife 3.0.16 counts an empty oven slot as a finished item because
 * getRecipe(EMPTY) == null. Use the normal single-item fallback when the
 * only things in a partially occupied oven are still cookable. */
@Mixin(value = OvenTopBlock.class, remap = false)
public abstract class OvenPeelMixin {
    // First EMPTY initializes the batch after the peel check and bare-hand heat damage.
    @Inject(method = "lambda$useItemOn$1", at = @At(value = "FIELD", ordinal = 0,
            target = "Lnet/minecraft/world/item/ItemStack;EMPTY:Lnet/minecraft/world/item/ItemStack;"),
            cancellable = true, require = 1)
    private void tfcr$recoverRawItem(ItemStack held, Player player, Level level, BlockPos pos,
                                   BlockState state, OvenTopBlockEntity oven, IItemHandler slots,
                                   CallbackInfoReturnable<ItemInteractionResult> result) {
        if (slots.getSlots() != 4) return;
        int occupied = 0;
        for (int i = 0; i < 4; i++) {
            ItemStack stack = slots.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            var food = FoodCapability.get(stack);
            if ((food != null && food.hasTrait(FLFoodTraits.OVEN_BAKED))
                    || WrappedHeatingRecipe.getRecipe(stack) == null) return;
            occupied++;
        }
        if (occupied > 0 && occupied < 4) {
            result.setReturnValue(FLHelpers.takeOneAny(level, 0, 3, slots, player));
        }
    }
}
