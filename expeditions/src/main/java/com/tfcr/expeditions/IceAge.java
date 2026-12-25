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
    private static volatile boolean local;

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
        owner = new WeakReference<>(server);
    }

    static void stopped(ServerStoppedEvent event) {
        if (owner.refersTo(event.getServer())) {
            owner.clear();
            enabled = false;
        }
    }

    public static boolean active(MinecraftServer server) {
        return server != null && (owner.refersTo(server) ? enabled : server.getWorldData().getGameRules().getBoolean(RULE));
    }

    static void sync(boolean value) { local = value; }

    public static boolean front(long ticks) {
        return Math.floorMod(Math.floorDiv(ticks, 24000L), 6) == 5;
    }

    public static int untilFront(long ticks) {
        return 5 - Math.floorMod(Math.floorDiv(ticks, 24000L), 6);
    }

    /** Leave annual averages, spawn validity, geology, other dimensions and deep caves alone. */
    public static float reduce(float temperature, LevelReader reader, int y, long ticks) {
        if (y <= 0 || !(reader instanceof Level level) || level.dimension() != Level.OVERWORLD
                || !(level.isClientSide ? local : enabled)) return temperature;
        float scale = y >= 63 ? 1f : y / 63f;
        return temperature - (front(ticks) ? 22f : 16f) * scale;
    }

    private IceAge() {}
}
