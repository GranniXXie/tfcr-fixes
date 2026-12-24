package com.tfcr.tfcrfixes.client;

import com.copycatsplus.copycats.config.FeatureToggle;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.runtime.EmiReloadManager;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** EMI owns the index. Keep the normal item entries and register only disabled features as hidden. */
public final class CopycatsVisibility {
    private static Set<Item> lastDisabled;

    private CopycatsVisibility() {}

    private static Set<Item> disabled() {
        var items = new HashSet<Item>();
        for (var entry : BuiltInRegistries.ITEM.entrySet()) {
            var id = entry.getKey().location();
            if (id.getNamespace().equals("copycats") && !FeatureToggle.isEnabled(id)) items.add(entry.getValue());
        }
        return Set.copyOf(items);
    }

    public static synchronized void register(EmiRegistry registry) {
        Set<Item> hidden = disabled();
        if (!hidden.isEmpty()) registry.removeEmiStacks(s -> s.getKey() instanceof Item item && hidden.contains(item));
        lastDisabled = hidden;
    }

    public static void refresh() {
        synchronized (CopycatsVisibility.class) {
            if (lastDisabled == null) return; // A pending initial registration reads the current config.
            var current = disabled();
            if (current.equals(lastDisabled)) return;
            lastDisabled = current;
        }
        // If server toggles actually changed, let EMI serialize the refresh with any in-flight reload.
        EmiReloadManager.reload();
    }
}
