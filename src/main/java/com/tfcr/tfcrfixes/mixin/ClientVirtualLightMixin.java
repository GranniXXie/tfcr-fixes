package com.tfcr.tfcrfixes.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sable Dynamic Lights 2.0.1 hooks BlockLightEngine on both sides of a
 * physical client. Its virtual positions are render-thread-owned HashMaps.
 * A local server lighting pass must see only block emission, never a moving
 * client light (even when another dimension has the same coordinates).
 */
@Pseudo
@Mixin(targets = "fr0nick.sabledynlights.virtual.VirtualLightManager", remap = false)
public abstract class ClientVirtualLightMixin {
    @Inject(method = "getVirtualEmission(Lnet/minecraft/core/BlockPos;)I", at = @At("HEAD"), cancellable = true)
    private static void tfcr$readOnOwner(BlockPos pos, CallbackInfoReturnable<Integer> result) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || !client.isSameThread()) result.setReturnValue(0);
    }
}
