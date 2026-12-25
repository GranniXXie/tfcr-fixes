package com.tfcr.tfcrfixes.mixin;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compact reserves a mirrored range at the top of Voxy's 20-bit block IDs
 * for snow. Roxy bakes additional TFC colour variants ABOVE that range.
 * Mirroring one of those gives a negative ID, which still passes Compact's
 * "less than state count" test and makes a dry model collect snow quads.
 * Leave all packed IDs, including virtual ice and true snow, to Compact.
 */
@Pseudo
@Mixin(targets = "com.teamtea.eclipticseasons_voxycompact.compat.voxy.VoxyTool", remap = false)
public abstract class SeasonalModelRangeMixin {
    @Inject(method = "fixId(Lme/cortex/voxy/common/world/other/Mapper;ILjava/util/function/IntConsumer;Ljava/util/function/Consumer;)I",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void tfcr$separateColourVariants(@Coerce Object mapper, int blockId, IntConsumer snowy,
                                                    Consumer<?> seasonal, CallbackInfoReturnable<Integer> cir) {
        if (blockId >= (1 << 20)) cir.setReturnValue(blockId);
    }
}
