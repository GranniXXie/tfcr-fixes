package com.tfcr.tfcrfixes.mixin;

import net.dries007.tfc.common.items.BarrelBlockItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DataComponentIngredient.class, remap = false)
abstract class ContainerIngredientMixin {
    @Unique
    private static final ResourceLocation TFCR_WOODEN_BUCKET = ResourceLocation.parse("tfc:wooden_bucket");

    // TFC applies item size defaults after NeoForge has cached its examples. Rebuild
    // the matching example with current defaults, preserving the entire predicate.
    @Inject(method = "test", at = @At("HEAD"), cancellable = true, require = 1)
    private void tfcr$currentContainerDefaults(ItemStack input, CallbackInfoReturnable<Boolean> cir) {
        DataComponentIngredient ingredient = (DataComponentIngredient) (Object) this;
        if (!ingredient.isStrict() || input == null || input.isEmpty()
                || !ingredient.items().contains(input.getItemHolder())) return;
        if (!(input.getItem() instanceof BarrelBlockItem)
                && !TFCR_WOODEN_BUCKET.equals(BuiltInRegistries.ITEM.getKey(input.getItem()))) return;

        ItemStack expected = new ItemStack(input.getItemHolder(), 1, ingredient.components().asPatch());
        cir.setReturnValue(ItemStack.isSameItemSameComponents(input, expected));
    }
}
