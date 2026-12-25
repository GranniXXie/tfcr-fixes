package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.CargoBudget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.travelboy.firmapost.mail.MailHelper", remap = false)
abstract class PostBoxAdmissionMixin {
    @Inject(method = "isBannedItem", at = @At("HEAD"), cancellable = true)
    private static void tfcr$filterAttachment(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (CargoBudget.blockedInLetter(stack)) cir.setReturnValue(true);
    }
}
