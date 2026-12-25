package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.CargoBudget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.logistics.packager.PackagerBlockEntity", remap = false)
abstract class ParcelAdmissionMixin {
    // Only the simulated offer. No extraction has happened here.
    @ModifyExpressionValue(method = "attemptToSend", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/neoforged/neoforge/items/IItemHandler;extractItem(IIZ)Lnet/minecraft/world/item/ItemStack;"),
        require = 1, allow = 1)
    private ItemStack tfcr$filterOffer(ItemStack offer) {
        return CargoBudget.blockedInParcel(offer) ? ItemStack.EMPTY : offer;
    }
}
