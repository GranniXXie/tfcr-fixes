package com.tfcr.tfcrfixes.client;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.fml.ModList;

/** Client tick only. Keep ESTFC's demand queue live when there is no distant renderer. */
public final class RegionPrefetch {
    private static final RegionPrefetch ACTIVE = connect();
    private final VarHandle config, enabled, rendering, pending, sent;
    private boolean skipped;
    private int refreshTicks;

    private static RegionPrefetch connect() {
        if (Boolean.getBoolean("tfcr.stockRegionPrefetch")) return null;
        var mods = ModList.get();
        if (mods.isLoaded("distanthorizons") || !mods.isLoaded("voxy")) return null;
        var estfc = mods.getModContainerById("estfc");
        if (estfc.isEmpty() || !"0.1.6-beta".equals(estfc.get().getModInfo().getVersion().toString())) return null;
        try {
            var loader = RegionPrefetch.class.getClassLoader();
            return new RegionPrefetch(Class.forName("me.cortex.voxy.client.config.VoxyConfig", false, loader),
                Class.forName("me.xuan.estfc.client.RegionClimateCache", false, loader));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError missing) {
            return null;
        }
    }

    private RegionPrefetch(Class<?> voxy, Class<?> climate) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        config = lookup.findStaticVarHandle(voxy, "CONFIG", voxy);
        enabled = lookup.findVarHandle(voxy, "enabled", boolean.class);
        rendering = lookup.findVarHandle(voxy, "enableRendering", boolean.class);
        var cache = MethodHandles.privateLookupIn(climate, MethodHandles.lookup());
        pending = cache.findStaticVarHandle(climate, "PENDING_ORDER", Queue.class);
        sent = cache.findStaticVarHandle(climate, "SENT", ConcurrentHashMap.class);
    }

    public static void reset() {
        if (ACTIVE != null) {
            ACTIVE.skipped = false;
            ACTIVE.refreshTicks = 0;
        }
    }

    public static boolean scan() {
        var gate = ACTIVE;
        if (gate == null) return true;
        try {
            // Read the live config, including replacements. No file access or retained world.
            Object settings = gate.config.get();
            if (settings == null) return true;
            if (!(boolean) gate.enabled.get(settings) || !(boolean) gate.rendering.get(settings)) {
                gate.skipped = true;
                gate.refreshTicks = 0;
                return false;
            }
        } catch (RuntimeException | LinkageError unavailable) {
            return true;
        }
        if (gate.skipped) {
            gate.skipped = false;
            gate.refreshTicks = 600;
        }
        return true;
    }

    public static boolean firstScan(long lastScan) {
        return ACTIVE != null && lastScan == Long.MIN_VALUE;
    }

    public static boolean refresh(boolean original) {
        var gate = ACTIVE;
        if (gate == null || gate.refreshTicks == 0) return original;
        // Meshes may have been built before the first reply. Ask the original refresh
        // path once after the batch drains, with ESTFC's own 30 s timeout as a fallback.
        if (--gate.refreshTicks > 0 && (!((Queue<?>) gate.pending.get()).isEmpty()
                || !((Map<?, ?>) gate.sent.get()).isEmpty())) return original;
        gate.refreshTicks = 0;
        return true;
    }
}
