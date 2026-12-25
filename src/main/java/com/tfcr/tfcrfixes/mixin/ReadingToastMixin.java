package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.client.ReadWithoutToasts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ToastComponent.class)
public abstract class ReadingToastMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void tfcr$deferToasts(GuiGraphics graphics, CallbackInfo ci) {
        if (Minecraft.getInstance().screen instanceof ReadWithoutToasts) ci.cancel();
    }
}
