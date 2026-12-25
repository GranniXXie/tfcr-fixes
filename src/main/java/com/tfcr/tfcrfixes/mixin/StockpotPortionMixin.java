package com.tfcr.tfcrfixes.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** StockpotBlockEntity consumes one item. The soup-base integration operates on
 * a copy, so it must see exactly the same portion. Keep the caller's inventory,
 * drain/fill rules and existing fluid components under their usual owners.
 */
@Pseudo
@Mixin(targets = "com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity", remap = false)
public abstract class StockpotPortionMixin {
    private static final String BASE = "Lcom/github/ysbbbbbb/kaleidoscopecookery/api/recipe/soupbase/ISoupBase;";
    private static final String EXCHANGE = "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;";

    @ModifyArg(method = "addSoupBase", at = @At(value = "INVOKE", target = BASE + "getReturnContainer" + EXCHANGE), index = 2)
    private ItemStack tfcr$pourOne(ItemStack held) {
        return held.getCount() > 1 ? held.copyWithCount(1) : held;
    }

    @ModifyArg(method = "removeSoupBase", at = @At(value = "INVOKE", target = BASE + "getReturnSoupBase" + EXCHANGE), index = 2)
    private ItemStack tfcr$drawOne(ItemStack held) {
        return held.getCount() > 1 ? held.copyWithCount(1) : held;
    }
}
