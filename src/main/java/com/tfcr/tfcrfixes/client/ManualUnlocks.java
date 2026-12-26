package com.tfcr.tfcrfixes.client;

import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * Index the advancement keys of the active Engineer's Manual on the resource
 * preparation worker. The client still lets IE build and localise its own book.
 * Include add-ons and resource overrides, even those using non-IE namespaces.
 */
public final class ManualUnlocks extends SimplePreparableReloadListener<Set<ResourceLocation>> {
    private static volatile Set<ResourceLocation> required = Set.of();

    public static void register(IEventBus bus) {
        bus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener(new ManualUnlocks()));
    }

    public static boolean unrelated(ResourceLocation id) {
        var snapshot = required;
        // An empty or unreadable index is not evidence that we can skip anything.
        return !snapshot.isEmpty() && !snapshot.contains(id);
    }

    @Override
    protected Set<ResourceLocation> prepare(ResourceManager manager, ProfilerFiller profiler) {
        var keys = new HashSet<ResourceLocation>();
        try {
            var files = manager.listResources("manual", name -> name.getPath().endsWith(".json"));
            for (var resource : files.values()) {
                try (var reader = resource.openAsReader()) {
                    var data = JsonParser.parseReader(reader);
                    if (!data.isJsonObject()) continue;
                    var requirement = data.getAsJsonObject().get("require_advancement");
                    if (requirement != null) keys.add(ResourceLocation.parse(requirement.getAsString()));
                }
            }
            return Set.copyOf(keys);
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().warn("Could not index the Engineer's Manual, using IE's normal toast handler", ex);
            return Set.of();
        }
    }

    @Override
    protected void apply(Set<ResourceLocation> keys, ResourceManager manager, ProfilerFiller profiler) {
        required = keys;
    }
}
