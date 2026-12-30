package com.tfcr.tfcrfixes.mixin;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cuisine TFC already checks placed skillets in RightClickBlock. */
@Pseudo
@Mixin(targets = "dev.xkmc.cuisinedelight.content.item.CuisineSkilletItem", remap = false)
abstract class CuisineSkilletInputMixin {
    // Only a recognized ingredient reaches this side check. Reject before the
    // client plays the sound or the server changes speed and splits the stack.
    @Inject(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
        slice = @Slice(
            from = @At(value = "INVOKE", target = "Ldev/xkmc/cuisinedelight/content/logic/IngredientConfig;"
                + "getEntry(Lnet/minecraft/world/item/ItemStack;)"
                + "Ldev/xkmc/cuisinedelight/content/logic/IngredientConfig$IngredientEntry;"),
            to = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;split(I)Lnet/minecraft/world/item/ItemStack;")),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isClientSide()Z"),
        cancellable = true, require = 1, allow = 1)
    private void tfcr$checkSkilletInput(Level level, Player player, InteractionHand panHand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        var inputHand = panHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (!FoodCapability.isRotten(player.getItemInHand(inputHand))) return;
        if (!level.isClientSide()) player.displayClientMessage(Component.translatable("tfc.tooltip.food_rotten"), true);
        cir.setReturnValue(InteractionResultHolder.fail(player.getItemInHand(panHand)));
    }
}
