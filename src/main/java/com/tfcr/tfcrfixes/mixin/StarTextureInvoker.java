package com.tfcr.tfcrfixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "dev.devce.rocketnautics.client.SkyHandler", remap = false)
public interface StarTextureInvoker {
    @Invoker("ensureStarPlasmaTexture")
    static void tfcr$prepareStar() {
        throw new AssertionError();
    }
}
