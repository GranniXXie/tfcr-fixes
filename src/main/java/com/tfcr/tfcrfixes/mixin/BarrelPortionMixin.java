package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.dries007.tfc.common.recipes.InstantFluidBarrelRecipe;
import net.dries007.tfc.common.recipes.input.BarrelInventory;
import net.dries007.tfc.config.TFCConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A single tank cannot keep leftover primary fluid beside the product.
 * Decline an incomplete or overflowing batch before TFC drains either source.
 * TFC still performs every successful transfer, including container returns.
 */
@Mixin(value = InstantFluidBarrelRecipe.class, remap = false)
public abstract class BarrelPortionMixin {
    @Unique
    private boolean tfcr$vinegarBatch() {
        var recipe = (InstantFluidBarrelRecipe) (Object) this;
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(recipe.getOutputFluid().getFluid());
        return id != null && id.getNamespace().equals("tfc")
                && (id.getPath().equals("brine") || id.getPath().equals("milk_vinegar"));
    }

    @ModifyReturnValue(method = "matches(Lnet/minecraft/world/item/ItemStack;Lnet/neoforged/neoforge/fluids/FluidStack;)Z",
            at = @At("RETURN"))
    private boolean tfcr$wholeBatch(boolean matched, ItemStack input, FluidStack primary) {
        if (!matched || !tfcr$vinegarBatch()) return matched;
        var recipe = (InstantFluidBarrelRecipe) (Object) this;
        int unit = recipe.getInputFluid().amount();
        if (unit <= 0 || primary.getAmount() % unit != 0) return false;
        long batches = primary.getAmount() / unit;
        long needed = batches * recipe.getAddedFluid().amount();
        if (needed <= 0 || needed > Integer.MAX_VALUE
                || batches * recipe.getOutputFluid().getAmount() > TFCConfig.SERVER.barrelCapacity.get()) return false;
        var handler = input.copyWithCount(1).getCapability(Capabilities.FluidHandler.ITEM);
        if (handler == null) return false;
        FluidStack sample = handler.drain((int) needed, IFluidHandler.FluidAction.SIMULATE);
        return sample.getAmount() == needed && recipe.getAddedFluid().test(sample);
    }

    @ModifyReturnValue(method = "matches(Lnet/dries007/tfc/common/recipes/input/BarrelInventory;)Z", at = @At("RETURN"))
    private boolean tfcr$tankCapacity(boolean matched, BarrelInventory inv) {
        if (!matched || !tfcr$vinegarBatch()) return matched;
        var recipe = (InstantFluidBarrelRecipe) (Object) this;
        long batches = inv.getFluidInTank(0).getAmount() / recipe.getInputFluid().amount();
        return batches * recipe.getOutputFluid().getAmount() <= inv.getTankCapacity(0);
    }

    @Inject(method = "assembleOutputs", at = @At("HEAD"), cancellable = true)
    private void tfcr$recheckBeforeDrain(BarrelInventory inv, CallbackInfo ci) {
        if (tfcr$vinegarBatch() && !((InstantFluidBarrelRecipe) (Object) this).matches(inv)) ci.cancel();
    }
}
