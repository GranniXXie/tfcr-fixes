package com.tfcr.tfcrfixes.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeItem.RecipeRecord;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Ponder for KC 1.0.0 compiled this stockpot example against the old three-argument record.
 * KC 1.7's stockpot factory sets the new flag to false. Leave updated scenes untouched. */
@Pseudo
@Mixin(targets = "com.mastermarisa.ponderforkc.ponder.scene.RecipeItemScenes", remap = false)
public abstract class CookerySceneMixin {
    @Redirect(method = "introduction", require = 0, at = @At(value = "NEW", target =
        "(Ljava/util/List;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/resources/ResourceLocation;)"
      + "Lcom/github/ysbbbbbb/kaleidoscopecookery/item/RecipeItem$RecipeRecord;"))
    private static RecipeRecord tfcr$stockpotRecord(List<ItemStack> ingredients, ItemStack dish, ResourceLocation type) {
        return new RecipeRecord(ingredients, dish, type, false);
    }
}
