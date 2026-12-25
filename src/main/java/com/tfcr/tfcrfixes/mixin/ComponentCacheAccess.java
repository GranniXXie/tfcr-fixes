package com.tfcr.tfcrfixes.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.util.EncoderCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DataComponents.class)
public interface ComponentCacheAccess {
    @Accessor("ENCODER_CACHE")
    static EncoderCache tfcr$encoderCache() { throw new AssertionError(); }
}
