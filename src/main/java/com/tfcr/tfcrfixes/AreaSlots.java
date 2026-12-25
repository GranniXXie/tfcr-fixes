package com.tfcr.tfcrfixes;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.dries007.tfc.world.layer.framework.Area;

/**
 * Some TFC areas close over a region layer and its generator. A plain
 * ThreadLocal on a pooled terrain worker can keep every old world live.
 * Keep active layers with the generator instead. No seed, layer order or
 * area cache is shared between threads or between worlds.
 */
public final class AreaSlots extends ThreadLocal<Area> {
    private final Supplier<Area> source;
    private final Map<Thread, Area> areas = new WeakHashMap<>();
    private final ThreadLocal<WeakReference<Area>> local = new ThreadLocal<>();

    public static ThreadLocal<Area> create(Supplier<Area> source) {
        return Boolean.getBoolean("tfcr.stockTerrainContexts") ? ThreadLocal.withInitial(source) : new AreaSlots(source);
    }

    private AreaSlots(Supplier<Area> source) {
        this.source = source;
    }

    @Override
    public Area get() {
        WeakReference<Area> ref = local.get();
        Area value = ref == null ? null : ref.get();
        if (value == null) set(value = source.get());
        return value;
    }

    @Override
    public void set(Area value) {
        synchronized (areas) {
            areas.put(Thread.currentThread(), value);
        }
        local.set(new WeakReference<>(value));
    }

    @Override
    public void remove() {
        synchronized (areas) {
            areas.remove(Thread.currentThread());
        }
        local.remove();
    }
}
