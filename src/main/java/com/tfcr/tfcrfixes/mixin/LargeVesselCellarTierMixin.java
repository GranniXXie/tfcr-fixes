package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.ClimateType;
import com.yukimods.firmalifehardcore.util.CellarInventoryHelper;
import net.dries007.tfc.common.blockentities.LargeVesselBlockEntity;
import net.dries007.tfc.common.blocks.devices.SealableDeviceBlock;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTrait;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HardCore applies a cellar trait on seal and clears it on unseal, but never updates sealed food. */
@Mixin(value = LargeVesselBlockEntity.class, remap = false)
public abstract class LargeVesselCellarTierMixin {
    // TFC passes a copy to applyTrait(PRESERVED). Strip stale shelf tiers before
    // HardCore's onSeal TAIL adds the current one; leave TFC's seal trait alone.
    @ModifyArg(method = "onSeal()V", at = @At(value = "INVOKE",
            target = "Lnet/dries007/tfc/common/component/food/FoodCapability;"
                    + "applyTrait(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Holder;)"
                    + "Lnet/minecraft/world/item/ItemStack;"), index = 0)
    private ItemStack tfcr_fixes$clearBeforeSeal(ItemStack copy) {
        CellarInventoryHelper.clearCellarTraits(copy);
        return copy;
    }

    @Dynamic("ClimateReceiver method added by HardCore's LargeVesselBlockEntityMixin")
    @Inject(method = "setValid(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ZI"
            + "Lcom/eerussianguy/firmalife/common/blockentities/ClimateType;)V", at = @At("TAIL"))
    private void tfcr_fixes$refreshSealedFood(Level level, BlockPos pos, boolean valid, int tier,
                                               ClimateType type, CallbackInfo ci) {
        LargeVesselBlockEntity vessel = (LargeVesselBlockEntity) (Object) this;
        if (type != ClimateType.CELLAR || level.isClientSide()
                || !vessel.getBlockState().getValue(SealableDeviceBlock.SEALED)) {
            return;
        }
        // Firmalife's own climate station can send valid=true with no HardCore tier.
        if (valid && (tier < 1 || tier > 3)) {
            return;
        }
        Holder<FoodTrait> target = valid ? CellarInventoryHelper.traitForTier(tier) : null;
        var inventory = vessel.getInventory();
        boolean changed = false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                // normalizeTraits reports even a refused applyTrait on rotten food as a change.
                changed |= CellarInventoryHelper.normalizeTraits(stack, FoodCapability.isRotten(stack) ? null : target);
            }
        }
        if (changed) {
            vessel.markForSync();
        }
    }
}
