package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.HangerBlockEntity;
import com.eerussianguy.firmalife.common.items.FLFoodTraits;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.yukimods.firmalifehardcore.util.CellarTierAccessor;
import net.dries007.tfc.common.component.food.FoodTrait;
import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;

/** Hangers override the shelf getter and have their own cancellable HardCore HEAD. */
@Mixin(value = HangerBlockEntity.class, remap = false)
public abstract class HangerCellarTierMixin {
    @WrapMethod(method = "getFoodTrait()Lnet/minecraft/core/Holder;", remap = false)
    private Holder<FoodTrait> tfcr_fixes$hangerTrait(Operation<Holder<FoodTrait>> original) {
        HangerBlockEntity hanger = (HangerBlockEntity) (Object) this;
        if (!hanger.isClimateValid()) {
            return original.call();
        }
        return switch (((CellarTierAccessor) hanger).firmalifehardcore$getCellarTier()) {
            case 1 -> FLFoodTraits.HUNG;
            case 2 -> FLFoodTraits.HUNG_2;
            case 3 -> FLFoodTraits.HUNG_3;
            default -> original.call();
        };
    }
}
