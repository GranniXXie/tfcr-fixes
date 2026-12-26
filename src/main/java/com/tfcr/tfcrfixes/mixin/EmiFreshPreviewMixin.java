package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.emi.emi.api.stack.ItemEmiStack;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.IFood;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ItemEmiStack.class, remap = false)
abstract class EmiFreshPreviewMixin {
    @Unique private static final TagKey<Item> tfcr$BREAD =
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "foods/bread"));

    // EMI 1.1.24 builds a new stack here. Leave the ingredient, its comparison key,
    // recipe transfers, player inventory, and deliberately rotten ingredients alone.
    @ModifyExpressionValue(method = {"render", "renderForBatch", "getTooltipText", "getTooltip"},
        at = @At(value = "INVOKE", target = "Ldev/emi/emi/api/stack/ItemEmiStack;getItemStack()Lnet/minecraft/world/item/ItemStack;"),
        require = 0)
    private ItemStack tfcr$timelessDisplay(ItemStack display) {
        IFood food = FoodCapability.get(display);
        if (!(food instanceof FoodPreviewDate source) || display.is(Items.ROTTEN_FLESH)) return display;
        long date = source.tfcr$storedDate();
        // Firmalife blue mold is the pack's one recipe explicitly requiring rotten bread.
        if (date >= 0 || (date == IFood.ROTTEN_FLAG && !display.is(tfcr$BREAD))) {
            return FoodCapability.setCreationDate(display, IFood.INVISIBLE_NEVER_DECAY_FLAG);
        }
        return display;
    }
}
