package com.tfcr.tfcrfixes.client;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.common.component.food.IFood;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * EMI builds its search index from creative-tab stacks at startup. TFC attaches a
 * food component with the current calendar date to those stacks, so after enough
 * in-game time every indexed TFC food turns rotten — the tooltip then hides the
 * nutrition values players are searching for.
 *
 * TFC itself uses creation date flag -2 (fresh, never decays) for the food stacks
 * it hands to its own EMI recipe displays. This plugin swaps every dated food
 * stack in the EMI index for its -2 equivalent. Stacks already carrying a display
 * flag (-1/-2/-3/-4) are left untouched. Recipe ingredients are not part of the
 * index and are unaffected.
 *
 * Also hide woodencog's unfinished items (missing models/textures).
 */
@EmiEntrypoint
public class TfcrEmiPlugin implements EmiPlugin {

    private static final long NON_DECAY_FLAG = -2L;

    @Override
    public void register(EmiRegistry registry) {
        // Remove junk stacks and every dated (decaying) food stack from the index.
        // NOTE: removeEmiStacks() only stores the predicate — EMI defers evaluation
        // to EmiStackList.bake(), which runs AFTER all plugins' register() calls.
        // Collecting replacement stacks from inside the predicate therefore always
        // yields an empty list at addEmiStack() time. That was the bug that left
        // rotten food in the index with no fresh replacement.
        registry.removeEmiStacks(stack -> {
            ItemStack itemStack = stack.getItemStack();
            if (itemStack.isEmpty()) {
                return false;
            }
            if (isHiddenJunk(itemStack)) {
                return true;
            }
            IFood food = FoodCapability.get(itemStack);
            if (food == null) {
                return false;
            }
            long date = food.getCreationDate();
            // Dated stacks (>= 0) rot over time in the index; stacks already
            // sanitized to ROTTEN_FLAG (-4) are rotten forever. Both must go —
            // the -2 never-decay variants added below are their replacements.
            // -1 (transient, TFC recipe outputs) and -3 (visible never-decay)
            // display as fresh and stay.
            return date >= 0 || date == -4L;
        });

        // Add the never-decaying (-2) variant of every food item straight from the
        // item registry, independent of the deferred removal above. The -2 flag is
        // TFC's "invisible never-decay" marker (no tooltip), the same one TFC uses
        // for its own EMI recipe displays, so nutrition tooltips stay readable.
        // Items whose default stack already carries a flag (< 0) are skipped.
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack def = item.getDefaultInstance();
            if (def.isEmpty()) {
                continue;
            }
            IFood food = FoodCapability.get(def);
            if (food == null || food.getCreationDate() < 0) {
                continue;
            }
            registry.addEmiStack(EmiStack.of(FoodCapability.setCreationDate(def.copy(), NON_DECAY_FLAG)));
        }
    }

    private static boolean isHiddenJunk(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return com.tfcr.tfcrfixes.SimpleBoats.retired(id)
            || id.getNamespace().equals("woodencog") && id.getPath().endsWith("/unfinished");
    }
}
