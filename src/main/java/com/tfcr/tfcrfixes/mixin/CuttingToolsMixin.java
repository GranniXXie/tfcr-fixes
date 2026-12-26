package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tfcr.tfcrfixes.client.CuttingTools;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.integration.emi.EMIPlugin", remap = false)
public abstract class CuttingToolsMixin {
    // The result goes directly to EmiIngredient.of. Keep cooking, cutting inputs,
    // outputs, the recipe instance itself, and server-side matching untouched.
    @ModifyExpressionValue(method = "register(Ldev/emi/emi/api/EmiRegistry;)V", at = @At(value = "INVOKE",
        target = "Lvectorwing/farmersdelight/common/crafting/CuttingBoardRecipe;getTool()Lnet/minecraft/world/item/crafting/Ingredient;"),
        require = 0)
    private Ingredient tfcr$cuttingDisplay(Ingredient tool, @Share("axeTools") LocalRef<CuttingTools> local) {
        if (local.get() == null) local.set(new CuttingTools());
        return local.get().display(tool);
    }
}
