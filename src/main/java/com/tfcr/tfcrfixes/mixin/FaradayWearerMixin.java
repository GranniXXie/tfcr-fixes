package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.items.FaradaySuitItem", remap = false)
abstract class FaradayWearerMixin {
    // An unowned Tesla coil has no attacker. IE 12.4.2 passes null to the
    // overload that asks a living entity for its level, even for an intact suit.
    @WrapOperation(method = "onStrike", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"),
            require = 1, allow = 1)
    private void tfcr$wear(ItemStack stack, int amount, LivingEntity owner, EquipmentSlot slot,
                           Operation<Void> original, @Local(argsOnly = true) LivingEntity wearer) {
        original.call(stack, amount, owner != null ? owner : wearer, slot);
    }
}
