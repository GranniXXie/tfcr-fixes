package com.tfcr.tfcrfixes.client;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import net.rasanovum.roxy.tfc.TfcVoxyBridge;

/** Roxy 0.4.2.1's bridge lives in the plugin layer, outside game mixins.
 * Its public forceRefresh also requests a sweep of all resident meshes.
 * Use the existing budgeted colour queues on a winter stage change instead. */
final class RoxyWinterRefresh {
    private static boolean warned;

    static void request(Object level) {
        try {
            Class<?> bridge = TfcVoxyBridge.class;
            if (level == null || field(bridge, "world").get(null) != level) return;
            Object factory = field(bridge, "active").get(null);
            if (factory == null || field(factory.getClass(), "level").get(factory) != level) return;

            // Roxy coalesces this flag and consumes it after any active scan.
            // A new world or disabled integration clears it automatically.
            AtomicBoolean overflow = (AtomicBoolean) field(bridge, "dirtyOverflow").get(null);
            overflow.set(true);

            // Fallback entries ignore the global revision. Only touch this
            // small table (at most 4096 entries), never the section mappings.
            // Roxy's own scan admits at most 64 of these per client tick.
            var fallbacks = (ConcurrentMap<?, ?>) field(factory.getClass(), "fallbacks").get(factory);
            Field dirty = null;
            for (Object entry : fallbacks.values()) {
                if (dirty == null) dirty = field(entry.getClass(), "dirty");
                dirty.setLong(entry, dirty.getLong(entry) + 1L);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unsupported) {
            if (!warned) {
                warned = true;
                LogUtils.getLogger().warn("Roxy winter refresh unavailable, keeping its daily update", unsupported);
            }
        }
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        if (!field.trySetAccessible()) throw new IllegalAccessException(name);
        return field;
    }

    private RoxyWinterRefresh() {}
}
