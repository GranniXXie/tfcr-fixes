package com.tfcr.expeditions;

import com.tfcr.tfcrfixes.TravelLunch;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

final class Outfit {
    private static final TagKey<Item> LAYERS = tag("warm_clothes");

    private static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, Expeditions.id(path)); }

    static int worn(ServerPlayer p) {
        int n = 0;
        for (var stack : p.getArmorSlots()) if (stack.is(LAYERS)) n++;
        return n;
    }

    static boolean hasMeals(ServerPlayer p) {
        int meals = 0;
        for (int slot = 0; slot < 36; slot++) {
            meals += portions(p.getInventory().getItem(slot));
            if (meals >= 4) return true;
        }
        return false;
    }

    private static int portions(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(TravelLunch.BOX.get())) {
            var key = BuiltInRegistries.DATA_COMPONENT_TYPE.get(
                net.minecraft.resources.ResourceLocation.parse("tfcr_fixes:portions"));
            if (key != null && stack.get(key) instanceof ItemContainerContents contents) {
                int n = 0;
                for (var meal : contents.nonEmptyItems()) {
                    if (edible(meal)) n++;
                    if (n == 4) break;
                }
                return n;
            }
            return 0;
        }
        return edible(stack) ? stack.getCount() : 0;
    }

    private static boolean edible(ItemStack stack) {
        var food = FoodCapability.get(stack);
        return food != null && !food.isRotten() && food.getData().hunger() > 0;
    }
}
