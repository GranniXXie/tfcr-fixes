package com.tfcr.tfcrfixes.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dries007.tfc.common.component.TFCComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FirmaLife's baked pumpkin pie keeps the actual metal pan in tfc:bowl.
 * The pot's initial vanilla container lookup can't see that component. */
@Mixin(value = PotBlockEntity.class, remap = false)
abstract class PiePanMixin {
    @WrapOperation(method = "takeOutWithCarrier", at = @At(value = "INVOKE",
        target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/blockentity/kitchen/PotBlockEntity;reset()V"),
        require = 1, allow = 1)
    private void tfcr$returnPan(PotBlockEntity pot, Operation<Void> clear, Level level,
                                LivingEntity cook, ItemStack carrier, ItemStack result) {
        ItemStack pan = ItemStack.EMPTY;
        if (cook instanceof ServerPlayer && !level.isClientSide()) {
            for (ItemStack input : pot.getInputs()) {
                if (!input.is(Items.PUMPKIN_PIE)) continue;
                var bowl = input.get(TFCComponents.BOWL);
                if (bowl == null) continue;
                ItemStack held = bowl.stack();
                if (held.getCount() == 1 && BuiltInRegistries.ITEM.getKey(held.getItem())
                    .equals(ResourceLocation.parse("firmalife:pie_pan"))
                    && ItemUtils.getContainerItem(input) != held.getItem()) {
                    pan = held.copy();
                    break; // Both supported recipes use a single pie.
                }
            }
        }
        clear.call(pot);
        if (!pan.isEmpty() && cook instanceof ServerPlayer player) {
            player.getInventory().placeItemBackInInventory(pan);
        }
    }
}
