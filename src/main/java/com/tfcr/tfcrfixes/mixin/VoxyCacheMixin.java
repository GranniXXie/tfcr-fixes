package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.client.SectionBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Change only the requested secondary-cache capacity. Native locking, eviction and persistence are unchanged. */
@Pseudo
@Mixin(targets = "me.cortex.voxy.common.world.ActiveSectionTracker", remap = false)
public abstract class VoxyCacheMixin {
    @ModifyVariable(method = "<init>(ILme/cortex/voxy/common/world/ActiveSectionTracker$SectionLoader;ILme/cortex/voxy/common/world/WorldEngine;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private static int tfcr$secondaryCache(int requested) {
        return SectionBudget.sections(requested);
    }
}
