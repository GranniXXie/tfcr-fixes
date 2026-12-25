package com.tfcr.tfcrfixes.mixin;

import java.lang.ref.WeakReference;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** IE dereferences these holders before assigning the next world. They retain
 * nothing strongly. The separate strong lastClientNet still needs cleanup.
 */
@Pseudo
@Mixin(targets = "com.tfcfix.notrottenfix.LegacyWorldCleanup", remap = false)
public abstract class WireCacheCleanupMixin {
    @Inject(method = "setStaticNull(Ljava/lang/Class;Ljava/lang/String;)V", at = @At("HEAD"),
            cancellable = true, require = 0)
    private static void tfcr$preserveWireHolders(Class<?> owner, String field, CallbackInfo ci) {
        if (!owner.getName().equals("blusunrize.immersiveengineering.api.wires.GlobalWireNetwork")) return;
        try {
            if (WeakReference.class.isAssignableFrom(owner.getDeclaredField(field).getType())) ci.cancel();
        } catch (NoSuchFieldException ignored) {
            // Another version of IE. Only intervene on a verified weak holder.
        }
    }
}
