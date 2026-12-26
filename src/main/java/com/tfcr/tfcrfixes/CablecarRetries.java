package com.tfcr.tfcrfixes;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Wait on the level clock used by Cablecars, with no timer thread or extra chunk tickets. */
public final class CablecarRetries {
    private CablecarRetries() {}

    private record Retry(long due, Runnable enqueue) {}
    private static final Map<ServerLevel, List<Retry>> pending = new IdentityHashMap<>();

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(CablecarRetries::tick);
        bus.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof ServerLevel level) pending.remove(level);
        });
        bus.addListener((ServerStoppedEvent event) ->
            pending.keySet().removeIf(level -> level.getServer() == event.getServer()));
    }

    /** Called only by restore and join-population retries on the owning server thread. */
    public static void after(ServerLevel level, int delay, Runnable enqueue) {
        pending.computeIfAbsent(level, ignored -> new ArrayList<>())
            .add(new Retry(level.getGameTime() + delay, enqueue));
    }

    private static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var retries = pending.get(level);
        if (retries == null) return;
        long now = level.getGameTime();
        // Each action only queues the original TickTask. It cannot run inside this iteration.
        var it = retries.iterator();
        while (it.hasNext()) {
            var retry = it.next();
            if (now >= retry.due()) {
                it.remove();
                retry.enqueue().run();
            }
        }
        if (retries.isEmpty()) pending.remove(level);
    }
}
