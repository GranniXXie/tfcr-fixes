package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.CargoBudget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.player.Player;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler", remap = false)
abstract class BackpackAdmissionMixin {
    @Inject(method = "isItemValid(ILnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Z",
        at = @At("HEAD"), cancellable = true)
    private void tfcr$limitBackpack(int slot, ItemStack stack, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (CargoBudget.oversized(stack)) cir.setReturnValue(false);
    }

    @Inject(method = "insertItem(ILnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"), cancellable = true)
    private void tfcr$limitInput(int slot, ItemStack stack, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (CargoBudget.oversized(stack)) cir.setReturnValue(stack);
    }
}
