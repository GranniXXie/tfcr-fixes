package com.tfcr.expeditions;

import java.lang.ref.WeakReference;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Vanilla copies the rule with level settings and serializes it in level.dat.
 * The rule belongs to the save and is edited through the permission-checked server command. */
public final class IceAge {
    private static volatile WeakReference<MinecraftServer> owner = new WeakReference<>(null);
    private static volatile boolean enabled;
    private static volatile boolean local;
    private static volatile long clientOrigin = WinterClock.NONE;

    public static final GameRules.Key<GameRules.BooleanValue> RULE = GameRules.register(
        "tfcrIceAge", GameRules.Category.MISC, GameRules.BooleanValue.create(true, IceAge::lock));

    private static void lock(MinecraftServer server, GameRules.BooleanValue value) {
        if (server != null && owner.refersTo(server) && value.get() != enabled) value.set(enabled, null);
    }

    static void starting(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        var rule = server.getWorldData().getGameRules().getRule(RULE);
        if (server.isDedicatedServer() && !server.getWorldData().overworldData().isInitialized()
                && System.getProperty("tfcr.iceAge") != null) rule.set(Boolean.getBoolean("tfcr.iceAge"), null);
        enabled = rule.get();
        owner = new WeakReference<>(server);
    }

    static void select(MinecraftServer server, boolean story) {
        if (!owner.refersTo(server) || enabled == story) return;
        if (story) WinterClock.resume(server, true);
        else WinterClock.pause();
        enabled = story;
        server.getWorldData().getGameRules().getRule(RULE).set(story, null);
        for (var player : server.getPlayerList().getPlayers()) {
            Winter.leave(player);
            Crossing.leave(player);
            Expeditions.sendSeason(player);
        }
    }

    static void stopped(ServerStoppedEvent event) {
        if (owner.refersTo(event.getServer())) {
            owner.clear();
            enabled = false;
            WinterClock.clear();
        }
    }

    public static boolean active(MinecraftServer server) {
        return server != null && (owner.refersTo(server) ? enabled : server.getWorldData().getGameRules().getBoolean(RULE));
    }

    public static boolean exodus(MinecraftServer server) {
        return server != null && owner.refersTo(server) && enabled;
    }

    public static boolean storyVisible() {
        return local && clientOrigin != WinterClock.NONE;
    }

    // The client origin is resynced on a mode change. Ordinary worlds have no frost stage.
    static long clientTimeLeft(long ticks) {
        long origin = clientOrigin;
        if (!local || origin == WinterClock.NONE) return -1L;
        return WinterClock.LIMIT - Math.clamp(ticks - origin, 0L, WinterClock.LIMIT);
    }

    public static long elapsed() { return WinterClock.elapsed(); }

    static void sync(boolean value, long origin) {
        clientOrigin = origin;
        local = value;
    }

    /** Leave annual averages, spawn validity, geology, other dimensions alone. */
    public static float reduce(float temperature, LevelReader reader, int y, long ticks) {
        if (!(reader instanceof Level level) || level.dimension() != Level.OVERWORLD
                || !(level.isClientSide ? local : enabled)) return temperature;
        float scale = Math.clamp(y / 63f, 0f, 1f);
        long origin = level.isClientSide ? clientOrigin : WinterClock.origin();
        // Startup has no synchronized origin yet. Never apply the retired fixed cold spell.
        return origin == WinterClock.NONE ? temperature : temperature - WinterClock.penalty(ticks - origin, scale);
    }

    public static boolean sealed(net.minecraft.world.level.LevelAccessor world) {
        return world instanceof net.minecraft.server.level.ServerLevel level && level.dimension() == Level.OVERWORLD
                && exodus(level.getServer()) && elapsed() >= WinterClock.LIMIT;
    }

    private IceAge() {}
}
