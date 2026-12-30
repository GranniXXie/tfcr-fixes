package com.tfcr.tfcrfixes.mixin;

import dev.xkmc.cuisinedelight.content.item.BaseFoodItem;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Both skillet paths deliver here after the meal's dynamic food data is set. */
@Pseudo
@Mixin(targets = {
    "dev.xkmc.cuisinedelight.content.item.PlateItem$PlayerTarget",
    "dev.xkmc.cuisinedelight.content.item.PlateItem$BlockTarget"
}, remap = false)
abstract class CuisinePlateFreshnessMixin {
    @Inject(method = "addItem(Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"), require = 1, allow = 1)
    private void tfcr$carrySkilletSpoilage(ItemStack meal, CallbackInfo ci) {
        if (!(meal.getItem() instanceof BaseFoodItem) || !FoodCapability.has(meal)) return;
        var cooked = BaseFoodItem.getData(meal);
        if (cooked == null) return;
        for (var entry : cooked.entries()) {
            var input = entry.stack();
            if (!input.isEmpty() && FoodCapability.isRotten(input)) {
                FoodCapability.setRotten(meal);
                return;
            }
        }
    }
}
