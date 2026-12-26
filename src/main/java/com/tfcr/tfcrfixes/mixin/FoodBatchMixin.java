package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.dries007.tfc.common.component.ItemStackHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * TFC already rounds new food to configured production batches. Allowing
 * another window here lets a destination stack silently extend an older
 * batch. Keep the production clock and explicit oldest-first merges intact.
 */
@Mixin(value = ItemStackHooks.class, remap = false)
abstract class FoodBatchMixin {
    @ModifyExpressionValue(method = "shouldFoodStacksStack", at = @At(value = "INVOKE",
        target = "Ljava/lang/Integer;intValue()I"), require = 1, allow = 1)
    private static int tfcr$noExtraBatchWindow(int configuredTicks) {
        return 0;
    }
}
