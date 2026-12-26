package com.tfcr.tfcrfixes.mixin;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.travelboy.handson_tfc_fishing.client.journal.GuideSpreads", remap = false)
public abstract class FishingJournalMixin {
    // The two grids on the left both point to the rod. Show both legal diagonals.
    // These are display objects only. No extra crafting recipes or unlocks.
    @Unique private static final Map<ShapedRecipe, ShapedRecipe> tfcr$mirrors = new WeakHashMap<>();

    @Inject(method = "recipe", at = @At("RETURN"), cancellable = true, require = 1)
    private static void tfcr$missingDiagrams(ResourceLocation id, CallbackInfoReturnable<Recipe<?>> cir) {
        if (cir.getReturnValue() != null) return;
        boolean rod = id.getNamespace().equals("minecraft") && id.getPath().equals("fishing_rod");
        if (!rod && !(id.getNamespace().equals("handson_tfc_fishing") && id.getPath().equals("wooden_reel"))) return;
        var world = Minecraft.getInstance().level;
        if (world == null) return;
        var key = ResourceLocation.fromNamespaceAndPath("handson_tfc_fishing", rod ? "rod" : "bone_hook");
        var holder = world.getRecipeManager().byKey(key).orElse(null);
        if (holder == null) return;
        if (!rod) {
            cir.setReturnValue(holder.value());
        } else if (holder.value() instanceof ShapedRecipe actual
                && actual.getWidth() == 3 && actual.getHeight() == 3) {
            var preview = tfcr$mirrors.get(actual);
            if (preview == null) {
                var slots = actual.getIngredients();
                for (int i = 0; i < 9; i++) {
                    boolean occupied = !slots.get(i).isEmpty();
                    if (occupied != (i == 2 || i == 4 || i == 6)) return;
                }
                var pattern = ShapedRecipePattern.of(Map.of('a', slots.get(2), 'b', slots.get(4),
                    'c', slots.get(6)), "a  ", " b ", "  c");
                preview = new ShapedRecipe(actual.getGroup(), actual.category(), pattern,
                    actual.getResultItem(world.registryAccess()).copy());
                tfcr$mirrors.put(actual, preview);
            }
            cir.setReturnValue(preview);
        }
    }
}
