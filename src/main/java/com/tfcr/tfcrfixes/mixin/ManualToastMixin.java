package com.tfcr.tfcrfixes.mixin;

import blusunrize.immersiveengineering.api.ManualHelper;
import blusunrize.immersiveengineering.mixin.accessors.client.AdvancementToastAccess;
import com.tfcr.tfcrfixes.client.ManualUnlocks;
import net.neoforged.neoforge.client.event.ToastAddEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** IE 12.4.2 lazily reads the complete book on the first advancement of any mod. */
@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.client.ClientEventHandler", remap = false)
public abstract class ManualToastMixin {
    @Inject(method = "onToast(Lnet/neoforged/neoforge/client/event/ToastAddEvent;)V",
            at = @At("HEAD"), cancellable = true)
    private void tfcr$skipColdBook(ToastAddEvent event, CallbackInfo callback) {
        if (event.getToast() instanceof AdvancementToastAccess toast
                && ManualUnlocks.unrelated(toast.getAdvancement().id())) {
            var manual = ManualHelper.getManual();
            if (manual != null && manual.contentsByName.isEmpty()) {
                // Return from this handler only. Do not cancel the original toast event.
                callback.cancel();
            }
        }
    }
}
