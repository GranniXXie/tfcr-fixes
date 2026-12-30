package org.tfcr.wok.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.vvxzv.ktfcc.common.utils.AllTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = PotBlockEntity.class, remap = false)
abstract class PotResultMixin {
    // KTFCC 写入碗组件早于森罗的容器检查。给取菜流程一份副本，
    // 避免空手或拿错容器时把无效的碗写回锅里，导致整锅无法存盘。
    @ModifyArg(method = "takeOutProduct", index = 3, require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/blockentity/kitchen/PotBlockEntity;takeOutWithCarrier(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private ItemStack tfcr$copyBeforeServing(ItemStack dish) {
        return dish.is(AllTags.Items.DISHES) ? dish.copy() : dish;
    }
}
