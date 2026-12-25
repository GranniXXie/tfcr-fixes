package com.tfcr.tfcrfixes.mixin;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PELF 2.0.0 offers the CreateQoL fuel map even when its only fluid is absent. */
@Pseudo
@Mixin(targets = "com.xenrao.portableengineliquidfuel.DatapackRegister", remap = false)
public abstract class EngineCompatPackMixin {
    @Inject(method = "registerBuiltinPack", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tfcr$onlyWhenPresent(AddPackFindersEvent event, String name, String display, CallbackInfo ci) {
        if ("pelf_compat_createqol".equals(name) && !ModList.get().isLoaded("createqol")) ci.cancel();
    }
}
