package com.tfcr.tfcrfixes;

import java.lang.invoke.MethodHandles;
import java.util.Map;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Retire only JourneyMap TFC Integration's two per-server event listeners. */
final class MapSessions {
    private static final String ADDON = "journeymaptfcintegration";
    private static final String PACKAGE = "com.yukimods.journeymap.tfcintegration.plugin.server.";

    static void register() {
        if (Boolean.getBoolean("tfcr.stockMapSessions") || !ModList.get().isLoaded(ADDON)
                || !ModList.get().isLoaded("journeymap")) return;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerStoppedEvent.class, MapSessions::stopped);
    }

    private static void stopped(ServerStoppedEvent event) {
        if (ServerLifecycleHooks.getCurrentServer() != event.getServer()) return;
        // The distributed 1.0.3 jar declares 1.0.1. The final LevelEvent.Save has already run.
        var addon = ModList.get().getModContainerById(ADDON);
        if (addon.isEmpty() || !"1.0.1".equals(addon.get().getModInfo().getVersion().toString())) return;
        try {
            retire(NeoForge.EVENT_BUS, Class.forName(PACKAGE + "JMTFCServerPlugin"),
                Class.forName(PACKAGE + "ServerCache"), ChunkGenerator.class);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not retire JourneyMap TFC server listeners", unavailable);
        }
    }

    static void retire(IEventBus bus, Class<?> pluginType, Class<?> cacheType, Class<?> generatorType)
            throws ReflectiveOperationException {
        var access = MethodHandles.privateLookupIn(pluginType, MethodHandles.lookup());
        var instance = access.findStaticVarHandle(pluginType, "instance", pluginType);
        var slot = access.findVarHandle(pluginType, "serverCache", cacheType);
        var data = MethodHandles.privateLookupIn(cacheType, MethodHandles.lookup());
        var entries = data.findVarHandle(cacheType, "cache", Map.class);
        var generator = data.findVarHandle(cacheType, "checkedGenerator", generatorType);
        Object plugin = instance.get();
        if (plugin == null) return;
        Object cache = slot.get(plugin);
        if (cache == null || !instance.compareAndSet(plugin, null)) return;
        bus.unregister(plugin);
        bus.unregister(cache);
        slot.compareAndSet(plugin, cache, null);
        // Bus 8.0.5 retains its retired dispatch arrays until the next save/chunk event.
        // Drop only their in-memory payload. The addon's clearAll would delete the file.
        ((Map<?, ?>) entries.get(cache)).clear();
        generator.set(cache, null);
    }

    private MapSessions() {}
}
