package com.tfcr.tfcrfixes.mixin;

import com.google.common.cache.LoadingCache;
import net.minecraft.util.EncoderCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EncoderCache.class)
public interface EncoderEntries {
    @Accessor("cache")
    LoadingCache<?, ?> tfcr$entries();
}
