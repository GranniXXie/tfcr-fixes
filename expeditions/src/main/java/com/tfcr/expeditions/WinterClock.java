package com.tfcr.expeditions;

import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.file.Files;

/** One clock for the whole save. The calendar starts partway through the first TFC year. */
final class WinterClock extends SavedData {
    static final long DAY = 24_000L, LIMIT = 360 * DAY, NONE = Long.MIN_VALUE;
    private static final String NAME = "tfcr_last_summer";
    private static WinterClock state;
    private static volatile long anchor = NONE;
    private long last, spent;
    private boolean started;

    static boolean hasRun(MinecraftServer server) {
        return Files.isRegularFile(server.getWorldPath(LevelResource.ROOT).resolve("data/" + NAME + ".dat"));
    }

    static void start(ServerStartedEvent e) {
        var server = e.getServer();
        if (!IceAge.exodus(server)) return;
        Calendars.SERVER.setPlayersLoggedOn(!server.getPlayerList().getPlayers().isEmpty());
        var storage = server.overworld().getDataStorage();
        state = storage.computeIfAbsent(new SavedData.Factory<>(WinterClock::new, WinterClock::load), NAME);
        state.observe(Calendars.SERVER.getCalendarTicks());
        state.setDirty();
    }

    private static WinterClock load(CompoundTag tag, HolderLookup.Provider provider) {
        var state = new WinterClock();
        state.spent = Math.max(0, tag.getLong("elapsed"));
        state.last = tag.getLong("last");
        state.started = tag.contains("last");
        return state;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putLong("elapsed", spent);
        tag.putLong("last", last);
        return tag;
    }

    // Sleep counts. Setting the calendar back never restores a missed deadline.
    private void observe(long now) {
        if (started && last == now && anchor != NONE) return;
        if (started && now > last) spent += now - last;
        started = true;
        last = now;
        anchor = last - spent;
        setDirty();
    }

    static void tick(ServerTickEvent.Post event) {
        if (state == null) return;
        long before = anchor;
        state.observe(Calendars.SERVER.getCalendarTicks());
        if (before != anchor) {
            for (var player : event.getServer().getPlayerList().getPlayers()) Expeditions.sendSeason(player);
        }
    }

    static long origin() { return anchor; }
    static long elapsed() { return state == null ? 0 : state.spent; }
    static void clear() { state = null; anchor = NONE; }

    // A mild planting window, first hard frosts around mid-game, then permanent winter.
    static float penalty(long elapsed) { return penalty(elapsed, 1f); }
    static float penalty(long elapsed, float scale) {
        double t = Math.clamp((double) elapsed / LIMIT, 0, 1);
        double end = Math.max(0, (t - .8) * 5);
        return (float)((t * (4 + 40 * t)) * scale + 116 * end * end);
    }
}
