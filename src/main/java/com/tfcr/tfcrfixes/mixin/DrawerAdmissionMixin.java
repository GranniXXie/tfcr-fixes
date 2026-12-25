package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.CargoBudget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
    "com.buuz135.functionalstorage.inventory.BigInventoryHandler",
    "com.buuz135.functionalstorage.inventory.CompactingInventoryHandler",
    "com.buuz135.functionalstorage.inventory.ArmoryCabinetInventoryHandler",
    "com.buuz135.functionalstorage.inventory.item.DrawerStackItemHandler",
    "com.buuz135.functionalstorage.inventory.item.CompactingStackItemHandler"
}, remap = false)
abstract class DrawerAdmissionMixin {
    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true)
    private void tfcr$allowDrawerInput(int slot, ItemStack stack, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (CargoBudget.blockedInDrawer(stack)) cir.setReturnValue(stack);
    }

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void tfcr$checkDrawer(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (CargoBudget.blockedInDrawer(stack)) cir.setReturnValue(false);
    }
}
