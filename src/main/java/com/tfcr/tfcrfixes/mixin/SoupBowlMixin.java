package com.tfcr.tfcrfixes.mixin;

import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Restore the vanilla bowl conversion lost when food data is replaced.
 * Let Player.eat handle single, stacked, creative and overflow cases. */
@Mixin(Player.class)
public abstract class SoupBowlMixin {
    @ModifyVariable(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            argsOnly = true, at = @At("HEAD"), ordinal = 0)
    private FoodProperties tfcr$returnBowl(FoodProperties food, Level level, ItemStack stack, FoodProperties original) {
        if (food.usingConvertsTo().isPresent()) return food;
        if (!stack.is(Items.MUSHROOM_STEW) && !stack.is(Items.BEETROOT_SOUP)
                && !stack.is(Items.RABBIT_STEW) && !stack.is(Items.SUSPICIOUS_STEW)) return food;
        return new FoodProperties(food.nutrition(), food.saturation(), food.canAlwaysEat(), food.eatSeconds(),
                Optional.of(new ItemStack(Items.BOWL)), food.effects());
    }
}
