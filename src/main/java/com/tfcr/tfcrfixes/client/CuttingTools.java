package com.tfcr.tfcrfixes.client;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Arrays;
import java.util.stream.Stream;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Only for the tool display during one Farmer's Delight EMI registration. */
public final class CuttingTools {
    private static final String CLASS_NAME =
        "vectorwing.farmersdelight.common.crafting.ingredient.ItemAbilityIngredient";
    private record Access(Class<?> type, VarHandle ability, VarHandle stream) {}
    private static final Access ACCESS = connect();

    private Item[] choices;
    private boolean confirmed, disabled;

    private static boolean version(String mod, String expected) {
        return ModList.get().getModContainerById(mod)
            .filter(info -> expected.equals(info.getModInfo().getVersion().toString())).isPresent();
    }

    private static Access connect() {
        if (Boolean.getBoolean("tfcr.stockCuttingTools")) return null;
        try {
            if (!version("farmersdelight", "1.3.4") || !version("farmerstfc", "2.1.8-1.21.1")
                    || !version("emi", "1.1.24+1.21.1+neoforge")) return null;
            var type = Class.forName(CLASS_NAME, false, CuttingTools.class.getClassLoader());
            var lookup = MethodHandles.privateLookupIn(type, MethodHandles.lookup());
            return new Access(type, lookup.findVarHandle(type, "itemAbility", ItemAbility.class),
                lookup.findVarHandle(type, "itemStacks", Stream.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    public Ingredient display(Ingredient tool) {
        if (disabled || ACCESS == null || tool == null || tool.getClass() != Ingredient.class) return tool;
        var custom = tool.getCustomIngredient();
        if (custom == null || custom.getClass() != ACCESS.type
                || ACCESS.ability.get(custom) != ItemAbilities.AXE_DIG
                || ACCESS.stream.get(custom) != null) return tool;

        // Require two independent full scans in registration order before reusing
        // the list. Never cache a mutable stack or populate a later recipe's fields.
        if (!confirmed) {
            ItemStack[] actual = tool.getItems();
            if (actual.length == 0) return stop(tool);
            var observed = new Item[actual.length];
            for (int i = 0; i < observed.length; i++) {
                if (actual[i].isEmpty()) return stop(tool);
                var sample = new ItemStack(actual[i].getItem());
                if (!sample.canPerformAction(ItemAbilities.AXE_DIG) || !ItemStack.matches(actual[i], sample))
                    return stop(tool);
                observed[i] = actual[i].getItem();
            }
            if (choices == null) choices = observed;
            else if (Arrays.equals(observed, choices)) confirmed = true;
            else return stop(tool);
            return tool;
        }
        var fresh = new ItemStack[choices.length];
        for (int i = 0; i < choices.length; i++) {
            fresh[i] = new ItemStack(choices[i]);
            if (!fresh[i].canPerformAction(ItemAbilities.AXE_DIG)) return stop(tool);
        }
        return Ingredient.of(fresh);
    }

    private Ingredient stop(Ingredient original) {
        disabled = true;
        choices = null;
        return original;
    }
}
