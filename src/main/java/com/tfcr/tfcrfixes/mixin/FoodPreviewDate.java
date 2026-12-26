package com.tfcr.tfcrfixes.mixin;

import net.dries007.tfc.common.component.food.FoodComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Calling getCreationDate() sanitizes the shared component in place.
@Mixin(value = FoodComponent.class, remap = false)
interface FoodPreviewDate {
    @Accessor("creationDate") long tfcr$storedDate();
}
