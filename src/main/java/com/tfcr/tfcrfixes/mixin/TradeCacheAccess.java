package com.tfcr.tfcrfixes.mixin;

import net.mehvahdjukaar.moonlight.api.misc.SidedInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.moonlight.api.trades.ItemListingManager", remap = false)
public interface TradeCacheAccess {
    @Accessor("INSTANCE")
    static SidedInstance<?> tfcr$listings() { throw new AssertionError(); }
}
