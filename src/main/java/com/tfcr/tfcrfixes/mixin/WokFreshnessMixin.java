package com.tfcr.tfcrfixes.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cookery 1.7 stages the dish at start and keeps the inputs until serving.
 * Check only raw/cooking batches. Once cooked, the dish has its own clock. */
@Mixin(value = PotBlockEntity.class, remap = false)
abstract class WokFreshnessMixin {
    @Shadow private int status;
    @Shadow private int currentTick;
    @Shadow private int stirFryCount;
    @Shadow private Ingredient carrier;
    @Shadow private ItemStack result;

    @Unique
    private boolean tfcr$pauseSpoiledBatch() {
        if (status != 0 && status != 1) return false;
        var pot = (PotBlockEntity) (Object) this;
        var level = pot.getLevel();
        if (level == null || level.isClientSide()) return false;
        for (ItemStack stack : pot.getInputs()) {
            if (stack.isEmpty() || !FoodCapability.isRotten(stack)) continue;
            if (status == 0 && currentTick == -1) return true;
            // Keep the oil and the original inputs (including any real pan).
            // Only positive timers tick down, and only zero starts cooking.
            status = 0;
            currentTick = -1;
            stirFryCount = 0;
            carrier = Ingredient.EMPTY;
            result = ItemStack.EMPTY;
            pot.refresh();
            return true;
        }
        return false;
    }

    // Covers both starting with the spatula and starting on timeout, before
    // recipe selection (including the dynamic and suspicious fallbacks).
    @Inject(method = "startCooking", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void tfcr$checkBeforeCooking(CallbackInfo ci) {
        if (tfcr$pauseSpoiledBatch()) ci.cancel();
    }

    // The only status access in tickCooking is the transition to cooked.
    // Run once at the transition, never on every hot tick.
    @Inject(method = "tickCooking", at = @At(value = "FIELD",
        target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/blockentity/kitchen/PotBlockEntity;status:I"),
        cancellable = true, require = 1, allow = 1)
    private void tfcr$checkBeforeFinishing(CallbackInfo ci) {
        if (tfcr$pauseSpoiledBatch()) ci.cancel();
    }

    // Cold, interrupted and reloaded batches must be recoverable immediately.
    // Leave container checks, actual withdrawal and delivery to Cookery.
    @Inject(method = {"removeIngredient", "takeOutProduct"}, at = @At("HEAD"), require = 2, allow = 2)
    private void tfcr$checkBeforeHandling(CallbackInfoReturnable<Boolean> cir) {
        tfcr$pauseSpoiledBatch();
    }

    @Inject(method = "removeIngredient", at = @At("RETURN"), require = 1)
    private void tfcr$resumeAfterWithdrawal(CallbackInfoReturnable<Boolean> cir) {
        if (currentTick != -1 || status != 0 || !cir.getReturnValueZ()) return;
        var pot = (PotBlockEntity) (Object) this;
        if (pot.getLevel() == null || pot.getLevel().isClientSide()) return;
        if (!tfcr$pauseSpoiledBatch()) currentTick = 1200; // Cookery's normal loading window
        pot.refresh();
    }
}
