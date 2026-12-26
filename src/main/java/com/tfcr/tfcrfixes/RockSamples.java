package com.tfcr.tfcrfixes;

import java.util.concurrent.atomic.AtomicReferenceArray;
import net.dries007.tfc.world.settings.RockSettings;
import net.minecraft.core.Holder;
import net.neoforged.fml.ModList;

/** Bounded memo for one decoded rock table. No static map or worker-local references. */
public final class RockSamples {
    private record Pick(int area, int layer, Holder<RockSettings> rock) {}

    private final AtomicReferenceArray<Pick> slots = new AtomicReferenceArray<>(256);

    public static RockSamples create() {
        if (Boolean.getBoolean("tfcr.stockRockSamples")) return null;
        var loader = ModList.get();
        if (loader == null) return null;
        return loader.getModContainerById("tfc")
            .filter(mod -> "4.2.16".equals(mod.getModInfo().getVersion().toString()))
            .map(mod -> new RockSamples()).orElse(null);
    }

    private static int slot(int area, int layer) {
        return (area ^ (area >>> 16) ^ (layer * 31)) & 255;
    }

    public Holder<RockSettings> find(int area, int layer) {
        Pick hit = slots.get(slot(area, layer));
        return hit != null && hit.area == area && hit.layer == layer ? hit.rock : null;
    }

    public void remember(int area, int layer, Holder<RockSettings> rock) {
        slots.set(slot(area, layer), new Pick(area, layer, rock));
    }
}
