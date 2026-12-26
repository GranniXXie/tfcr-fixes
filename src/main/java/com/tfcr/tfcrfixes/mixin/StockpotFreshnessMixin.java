package com.tfcr.tfcrfixes.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotVisuals;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.serializer.StockpotRecipeSerializer;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cookery 1.7 keeps the original ingredients until the final covered tick. */
@Mixin(value = StockpotBlockEntity.class, remap = false)
abstract class StockpotFreshnessMixin {
    @Shadow private int status;
    @Shadow private int currentTick;
    @Shadow private int takeoutCount;
    @Shadow private int syrupUses;
    @Shadow private ResourceLocation recipeId;
    @Shadow private ItemStack result;
    @Unique private boolean tfcr$waitingForUncover;

    @Unique
    private boolean tfcr$hasSpoiledInput() {
        var pot = (StockpotBlockEntity) (Object) this;
        if (pot.getLevel() == null || pot.getLevel().isClientSide()) return false;
        for (ItemStack input : pot.getInputs()) {
            if (!input.isEmpty() && FoodCapability.isRotten(input)) return true;
        }
        return false;
    }

    @Unique
    private void tfcr$discardPreview() {
        // Preserve lid, liquid base and actual raw stacks for normal recovery.
        var pot = (StockpotBlockEntity) (Object) this;
        status = 1;
        currentTick = -1;
        takeoutCount = syrupUses = 0;
        recipeId = StockpotRecipeSerializer.EMPTY_ID;
        result = ItemStack.EMPTY;
        pot.visuals = StockpotVisuals.DEFAULT;
        pot.renderEntity = null;
        pot.refresh();
    }

    // Cancelling setRecipe itself would let tick mark the pot as cooking anyway.
    @Inject(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/blockentity/kitchen/StockpotBlockEntity;setRecipe(Lnet/minecraft/world/level/Level;)V"),
        cancellable = true, require = 1, allow = 1)
    private void tfcr$checkBeforeBoiling(CallbackInfo ci) {
        if (tfcr$waitingForUncover || tfcr$hasSpoiledInput()) {
            tfcr$waitingForUncover = true;
            ci.cancel();
        }
    }

    // The only clear in tick commits the dish. It runs before refresh.
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/NonNullList;clear()V"),
        cancellable = true, require = 1, allow = 1)
    private void tfcr$checkBeforeClearingInputs(CallbackInfo ci) {
        if (tfcr$hasSpoiledInput()) {
            tfcr$discardPreview();
            tfcr$waitingForUncover = true;
            ci.cancel();
        }
    }

    // Opening an unheated or reloaded pot must also permit immediate recovery.
    @Inject(method = "onLitClick", at = @At("HEAD"), require = 1, allow = 1)
    private void tfcr$onLidClick(Level level, LivingEntity cook, ItemStack held,
                                  CallbackInfoReturnable<Boolean> cir) {
        tfcr$waitingForUncover = false;
        if ((status != 1 && status != 2) || !tfcr$hasSpoiledInput()) return;
        if (status == 2) tfcr$discardPreview();
        if (cook instanceof ServerPlayer player && !held.isEmpty()) {
            player.displayClientMessage(Component.translatable("tfc.tooltip.food_rotten"), true);
        }
    }

    @Inject(method = "removeIngredient", at = @At("HEAD"), require = 1, allow = 1)
    private void tfcr$onRawWithdrawal(CallbackInfoReturnable<Boolean> cir) {
        tfcr$waitingForUncover = false;
        if (status == 2 && tfcr$hasSpoiledInput()) tfcr$discardPreview();
    }

    @Inject(method = "addIngredient", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void tfcr$keepFreshFoodOutOfSpoiledBatch(CallbackInfoReturnable<Boolean> cir) {
        if (status == 1 && tfcr$hasSpoiledInput()) cir.setReturnValue(false);
    }

    @Inject(method = "loadAdditional", at = @At("RETURN"), require = 1)
    private void tfcr$resetLidCache(CallbackInfo ci) {
        tfcr$waitingForUncover = false;
    }
}
