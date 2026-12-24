package com.tfcr.tfcrfixes.mixin;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AllTheLeaks 1.1.12 JEI UntrackedIssue001.clear() calls
 * RecipeTransferManagerAccessor.getUnsupportedContainers() and catches only java.lang.Exception.
 * In JEI 19.76.1.484 RecipeTransferManager no longer has the field "unsupportedContainers"
 * (moved to recipeTransferLifecycleManager), so AllTheLeaks' non-required accessor Mixin fails
 * with InvalidAccessorException yet still adds the accessor interface without the method body.
 * On LevelEvent.Unload (dimension switch / respawn via Minecraft.setLevel) clear() throws
 * AbstractMethodError (a LinkageError, NOT an Exception), crashing the client and aborting
 * all remaining LevelEvent.Unload listeners (which breaks memory cleanup for other mods).
 *
 * JEI 19.76 removed the unsupportedContainers cache entirely, so skipping this legacy clear is
 * safe and correct. Verified that no other class in AllTheLeaks calls this accessor.
 */
@Mixin(targets = "dev.uncandango.alltheleaks.leaks.client.mods.jei.UntrackedIssue001", remap = false)
public abstract class JeilegacyTransferCleanupGuardMixin {
    private static final Logger TFCR_JEI_GUARD_LOG = LogManager.getLogger("tfcr_fixes");

    @Inject(method = "clear", at = @At("HEAD"), cancellable = true, remap = false)
    private void tfcr_fixes$skipBrokenJeiTransferClear(CallbackInfo ci) {
        TFCR_JEI_GUARD_LOG.info("[TFCR] Cancelled legacy AllTheLeaks JEI clear() (JEI 19.76 unsupportedContainers removed; prevents AbstractMethodError)");
        ci.cancel();
    }
}
