package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.FoodShelfBlockEntity;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.yukimods.firmalifehardcore.util.CellarInventoryHelper;
import com.yukimods.firmalifehardcore.util.CellarTierAccessor;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.FoodTrait;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Wrap the whole getter, including HardCore's early return from its cancellable HEAD. */
@Mixin(value = FoodShelfBlockEntity.class, remap = false)
public abstract class FoodShelfCellarTierMixin {
    @WrapMethod(method = "getFoodTrait()Lnet/minecraft/core/Holder;", remap = false)
    private Holder<FoodTrait> tfcr_fixes$shelfTrait(Operation<Holder<FoodTrait>> original) {
        FoodShelfBlockEntity shelf = (FoodShelfBlockEntity) (Object) this;
        if (shelf.isClimateValid()) {
            int tier = ((CellarTierAccessor) shelf).firmalifehardcore$getCellarTier();
            if (tier >= 1 && tier <= 3) {
                return CellarInventoryHelper.traitForTier(tier);
            }
        }
        return original.call();
    }

    // setValid normally clears the family first. On reload HardCore skips that refresh
    // and the saved food can differ from the transient tier until the next broadcast.
    @ModifyArg(method = {"updatePreservation(Z)V",
            "use(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)"
                    + "Lnet/minecraft/world/ItemInteractionResult;"},
            at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/common/component/food/FoodCapability;"
                    + "applyTrait(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Holder;)"
                    + "Lnet/minecraft/world/item/ItemStack;"), index = 0)
    private ItemStack tfcr_fixes$beforePreserve(ItemStack stack, Holder<FoodTrait> current) {
        return tfcr_fixes$removeOtherTiers(stack, current);
    }

    // HardCore's use redirect expects a void removeTrait, whereas TFC 4.2.16 returns ItemStack.
    // Let Firmalife remove the current trait from the extracted stack or hand remainder.
    @ModifyArg(method = "use(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)"
                    + "Lnet/minecraft/world/ItemInteractionResult;",
            at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/common/component/food/FoodCapability;"
                    + "removeTrait(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/Holder;)"
                    + "Lnet/minecraft/world/item/ItemStack;"), index = 0)
    private ItemStack tfcr_fixes$beforeTake(ItemStack stack, Holder<FoodTrait> current) {
        return tfcr_fixes$removeOtherTiers(stack, current);
    }

    @Unique
    private ItemStack tfcr_fixes$removeOtherTiers(ItemStack stack, Holder<FoodTrait> current) {
        if (!stack.isEmpty()) {
            // Hanger inherits use and updatePreservation, but supplies its own HUNG family.
            for (Holder<FoodTrait> trait : ((FoodShelfBlockEntity) (Object) this).getPossibleTraits()) {
                if (trait != current) {
                    FoodCapability.removeTrait(stack, trait);
                }
            }
        }
        return stack;
    }
}
