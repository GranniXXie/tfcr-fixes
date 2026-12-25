package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.VatBlockEntity.VatInventory;
import com.eerussianguy.firmalife.common.recipes.VatRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Firmalife 3.0.16 handles unused input liquid in assembleOutputs for solid results.
 * Only relax the excess-liquid check for boiled eggs and nixtamal. */
@Mixin(value = VatRecipe.class, remap = false)
public abstract class StockWaterMixin {
    @Inject(method = "matches(Lcom/eerussianguy/firmalife/common/blockentities/VatBlockEntity$VatInventory;"
            + "Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"), cancellable = true)
    private void tfcr$allowSurplus(VatInventory pot, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        VatRecipe recipe = (VatRecipe) (Object) this;
        if (recipe.getOutputFluid().isPresent() || recipe.getJarOutput().isPresent() || recipe.getOutputItem().isEmpty()) return;
        var ingredient = recipe.getInputItem();
        var liquid = recipe.getInputFluid();
        var food = pot.getStackInSlot(0);
        var fluid = pot.getFluidInTank(0);
        if (ingredient.count() <= 0 || liquid.amount() <= 0 ||
            fluid.getAmount() / liquid.amount() <= food.getCount() / ingredient.count() ||
            !ingredient.test(food) || !liquid.test(fluid)) return;
        var output = recipe.getOutputItem().orElseThrow().getSingleStack(food.copy());
        var id = BuiltInRegistries.ITEM.getKey(output.getItem()).toString();
        if ("tfc:food/boiled_egg".equals(id) || "firmalife:food/cured_maize".equals(id)) cir.setReturnValue(true);
    }
}
