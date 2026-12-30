package com.tfcr.tfcrfixes.mixin;

import java.util.List;
import net.dries007.tfc.common.recipes.SimplePotRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = SimplePotRecipe.class, remap = false)
abstract class OreSlurryPotMixin {
    // TFC 4.2.16 normally emits one output per occupied input slot. CE uses one
    // pan for five fixed outputs. Keep the original pot's fluid and timing logic.
    @ModifyArg(method = "getOutput", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/common/recipes/SimplePotRecipe$SimpleOutput;<init>(Lnet/neoforged/neoforge/fluids/FluidStack;Ljava/util/List;)V"))
    private List<ItemStack> tfcr$recoverSlurryBatch(List<ItemStack> made) {
        if (made.size() != 1) return made;
        ItemStack first = made.getFirst();
        var id = BuiltInRegistries.ITEM.getKey(first.getItem());
        if (!id.getNamespace().equals("tfcoreprocessing_ce") || !id.getPath().startsWith("refined/")) return made;
        var outputs = ((SimplePotRecipe) (Object) this).getOutputItems();
        if (outputs.size() != 5 || first.getCount() != 1) return made;
        for (int i = 1; i < 4; i++) {
            ItemStack next = outputs.get(i).getEmptyStack();
            if (next.getCount() != 1 || !ItemStack.isSameItemSameComponents(first, next)) return made;
        }
        ItemStack pan = outputs.get(4).getEmptyStack();
        if (pan.getCount() != 1 || !BuiltInRegistries.ITEM.getKey(pan.getItem()).toString().equals("tfc:pan/empty")) return made;
        return List.of(first, first.copy(), first.copy(), first.copy(), pan.copy());
    }
}
