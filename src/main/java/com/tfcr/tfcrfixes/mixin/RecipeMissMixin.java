package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import net.dries007.tfc.common.recipes.RecipeHelpers;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RecipeHelpers.class, remap = false)
public abstract class RecipeMissMixin {
    @Unique private static final boolean tfcr$emptyRecipeIterator = tfcr$canUseEmptyIterator();

    @Unique
    private static boolean tfcr$canUseEmptyIterator() {
        if (Boolean.getBoolean("tfcr.stockRecipeMiss")) return false;
        ModList mods = ModList.get();
        if (mods == null) return false;
        var tfc = mods.getModContainerById("tfc").orElse(null);
        return tfc != null && "4.2.16".equals(tfc.getModInfo().getVersion().toString());
    }

    // TFC 4.2.16 passes getAll's result directly to a for-each loop. Its List.of()
    // default creates a ListItr on every miss. Keep all other collections intact.
    @ModifyExpressionValue(
        method = "getRecipe(Lnet/dries007/tfc/util/collections/IndirectHashCollection;Ljava/lang/Object;Ljava/lang/Object;)Lnet/dries007/tfc/common/recipes/IRecipePredicate;",
        at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/collections/IndirectHashCollection;getAll(Ljava/lang/Object;)Ljava/util/Collection;"),
        require = 0)
    private static <R> Collection<R> tfcr$recipeCandidates(Collection<R> recipes) {
        return tfcr$emptyRecipeIterator && recipes == List.of() ? Collections.emptyList() : recipes;
    }
}
