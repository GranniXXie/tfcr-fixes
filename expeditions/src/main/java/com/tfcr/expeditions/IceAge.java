package com.tfcr.expeditions;

import java.lang.ref.WeakReference;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Vanilla copies the rule with level settings and serializes it in level.dat.
 * Resolve it before FTB creates its quest index. No profile-wide preference. */
public final class IceAge {
    private static volatile WeakReference<MinecraftServer> owner = new WeakReference<>(null);
    private static volatile boolean enabled;
    private static volatile boolean local, escape;
    private static volatile long clientOrigin = WinterClock.NONE;

    public static final GameRules.Key<GameRules.BooleanValue> RULE = GameRules.register(
        "tfcrIceAge", GameRules.Category.MISC, GameRules.BooleanValue.create(false, IceAge::lock));

    private static void lock(MinecraftServer server, GameRules.BooleanValue value) {
        if (server != null && owner.refersTo(server) && value.get() != enabled) value.set(enabled, null);
    }

    static void starting(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        var rule = server.getWorldData().getGameRules().getRule(RULE);
        if (server.isDedicatedServer() && !server.getWorldData().overworldData().isInitialized()
                && Boolean.getBoolean("tfcr.iceAge")) rule.set(true, null);
        enabled = rule.get();
        escape = enabled && (!server.getWorldData().overworldData().isInitialized() || WinterClock.hasRun(server));
        owner = new WeakReference<>(server);
    }

    static void stopped(ServerStoppedEvent event) {
        if (owner.refersTo(event.getServer())) {
            owner.clear();
            enabled = escape = false;
            WinterClock.clear();
        }
    }

    public static boolean active(MinecraftServer server) {
        return server != null && (owner.refersTo(server) ? enabled : server.getWorldData().getGameRules().getBoolean(RULE));
    }

    public static boolean exodus(MinecraftServer server) {
        return server != null && owner.refersTo(server) && escape;
    }

    public static long elapsed() { return WinterClock.elapsed(); }

    static void sync(boolean value, long origin) {
        clientOrigin = origin;
        local = value;
    }

    public static boolean front(long ticks) {
        return Math.floorMod(Math.floorDiv(ticks, 24000L), 6) == 5;
    }

    public static int untilFront(long ticks) {
        return 5 - Math.floorMod(Math.floorDiv(ticks, 24000L), 6);
    }

    /** Leave annual averages, spawn validity, geology, other dimensions alone. */
    public static float reduce(float temperature, LevelReader reader, int y, long ticks) {
        if (!(reader instanceof Level level) || level.dimension() != Level.OVERWORLD
                || !(level.isClientSide ? local : enabled)) return temperature;
        float scale = Math.clamp(y / 63f, 0f, 1f);
        long origin = level.isClientSide ? clientOrigin : WinterClock.origin();
        if (origin != WinterClock.NONE)
            return temperature - WinterClock.penalty(ticks - origin, scale);
        if (!level.isClientSide && escape) return temperature;
        return temperature - (front(ticks) ? 22f : 16f) * scale;
    }

    public static boolean sealed(net.minecraft.world.level.LevelAccessor world) {
        return world instanceof net.minecraft.server.level.ServerLevel level && level.dimension() == Level.OVERWORLD
                && exodus(level.getServer()) && elapsed() >= WinterClock.LIMIT;
    }

    private IceAge() {}
}
