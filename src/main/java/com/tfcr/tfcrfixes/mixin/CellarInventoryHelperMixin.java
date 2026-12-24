package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.items.FLFoodTraits;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.yukimods.firmalifehardcore.util.CellarInventoryHelper;
import net.dries007.tfc.common.component.food.FoodTrait;
import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HardCore computes one-based preservation tiers, but its switch consumes zero-based tiers. */
@Mixin(value = CellarInventoryHelper.class, remap = false)
public abstract class CellarInventoryHelperMixin {
    @Inject(method = "traitForTier(I)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true)
    private static void tfcr_fixes$shelvedForTier(int tier, CallbackInfoReturnable<Holder<FoodTrait>> cir) {
        cir.setReturnValue(switch (tier) {
            case 3 -> FLFoodTraits.SHELVED_3;
            case 2 -> FLFoodTraits.SHELVED_2;
            default -> FLFoodTraits.SHELVED; // Tier 1 and the original non-null fallback.
        });
    }

    // A structurally valid cellar may still be too warm. Only the nullable position
    // lookup should return no trait, just as CellarTracker disables tier 0 receivers.
    @WrapOperation(method = "getCellarTrait(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)"
            + "Lnet/minecraft/core/Holder;",
            at = @At(value = "INVOKE", target = "Lcom/yukimods/firmalifehardcore/util/CellarInventoryHelper;"
                    + "traitForTier(I)Lnet/minecraft/core/Holder;"), remap = false)
    private static Holder<FoodTrait> tfcr_fixes$requirePreservationTier(int tier, Operation<Holder<FoodTrait>> original) {
        return tier > 0 ? original.call(tier) : null;
    }
}
