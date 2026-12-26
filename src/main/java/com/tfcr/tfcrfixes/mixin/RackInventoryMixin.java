package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.StringBlockEntity;
import com.eerussianguy.firmalife.common.items.FLFoodTraits;
import com.eerussianguy.firmalife.common.recipes.SmokingRecipe;
import com.llamalad7.mixinextras.sugar.Local;
import com.tfcr.tfcrfixes.BurningFuel;
import net.dries007.tfc.common.blockentities.FirepitBlockEntity;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = StringBlockEntity.class, remap = false)
abstract class RackInventoryMixin {
    // Merging first removes the entire stack. Finished meat cannot be reinserted.
    @ModifyReturnValue(method = "isItemValid", at = @At("RETURN"))
    private boolean tfcr$inputOnly(boolean valid, int slot, ItemStack held) {
        return valid && SmokingRecipe.getRecipe(held) != null;
    }

    // Player interactions already reset the clock. The item handler can bypass them.
    @Inject(method = "setAndUpdateSlots", at = @At("RETURN"))
    private void tfcr$restartBatch(int slot, CallbackInfo ci) {
        StringBlockEntity rack = (StringBlockEntity) (Object) this;
        if (slot == 0 && rack.getLevel() != null && !rack.getLevel().isClientSide) {
            rack.resetCounter();
        }
    }

    // Use the same 40-tick check on a lit, hot pit. This also covers the
    // last unit, which is no longer visible in the queued fuel slots.
    @Inject(method = "serverTick", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/common/blockentities/FirepitBlockEntity;getInventory()Lnet/neoforged/neoforge/items/IItemHandlerModifiable;"))
    private static void tfcr$burning(Level level, BlockPos pos, BlockState state, StringBlockEntity rack,
            CallbackInfo ci, @Local FirepitBlockEntity pit) {
        if (pit instanceof BurningFuel fire && fire.tfcr$poorSmoke()) {
            FoodCapability.applyTrait(rack.viewStack(), FLFoodTraits.RANCID_SMOKED);
            rack.resetCounter();
        }
    }
}
