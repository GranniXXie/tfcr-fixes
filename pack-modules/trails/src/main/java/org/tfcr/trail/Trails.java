
package org.tfcr.trail;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

/** Load on both sides. Only the authority may change AI, damage or yields. */
@Mod(Trails.ID)
public final class Trails {
    public static final String ID = "tfcr_trails";
    private static final ModConfigSpec.Builder CFG = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue ACTIVE = CFG.define("enabled", true);
    static final ModConfigSpec.ConfigValue<List<? extends String>> WORLDS =
        CFG.defineListAllowEmpty("dimensions", List.of("minecraft:overworld"),
            () -> "minecraft:overworld", s -> s instanceof String id && ResourceLocation.tryParse(id) != null);
    static final ModConfigSpec.IntValue RANGE = CFG.comment("Server census radius in blocks. Loaded chunks only.")
        .defineInRange("radius", 60, 8, 80);
    static final ModConfigSpec.IntValue PERIOD = CFG.comment("One staggered observation per animal over this many ticks.")
        .defineInRange("interval", 4, 2, 20);
    static final ModConfigSpec.IntValue SCAN = CFG.defineInRange("censusTicks", 20, 5, 100);
    static final ModConfigSpec.IntValue BUDGET = CFG.defineInRange("animalsPerTick", 32, 2, 128);
    static final ModConfigSpec.IntValue LIFE = CFG.defineInRange("lifetimeTicks", 2400, 100, 24000);
    static final ModConfigSpec.IntValue BLEED = CFG.defineInRange("bleedTicks", 600, 20, 12000);
    static final ModConfigSpec.DoubleValue RETAIN = CFG.defineInRange("snowRetention", 2.0, 1.0, 6.0);
    static final ModConfigSpec.DoubleValue PRINT = CFG.defineInRange("printSpacing", 1.35, 0.5, 8.0);
    static final ModConfigSpec.DoubleValue BLOOD = CFG.defineInRange("bloodSpacing", 0.85, 0.4, 8.0);
    static final ModConfigSpec.IntValue MAX_SIGNS = CFG.defineInRange("maxMarksPerDimension", 1536, 32, 4096);
    static final ModConfigSpec.IntValue SEND = CFG.defineInRange("syncTicks", 20, 10, 100);
    static final ModConfigSpec.IntValue DIST = CFG.defineInRange("printDistance", 18, 4, 40);
    static final ModConfigSpec.IntValue SNOW_DIST = CFG.defineInRange("snowDistance", 28, 4, 48);
    static final ModConfigSpec.DoubleValue SIGHT = CFG.defineInRange("vision", 1.0, 0.1, 2.0);
    static final ModConfigSpec.DoubleValue HEAR = CFG.defineInRange("hearing", 1.0, 0.1, 2.0);
    static final ModConfigSpec.DoubleValue SCENT = CFG.defineInRange("scent", 1.0, 0.1, 2.0);
    static final ModConfigSpec.DoubleValue FEAR = CFG.defineInRange("flightThreshold", 60.0, 1.0, 500.0);
    static final ModConfigSpec.IntValue COOLDOWN = CFG.defineInRange("fleeCooldownTicks", 40, 10, 200);
    static final ModConfigSpec.DoubleValue RUN = CFG.defineInRange("fleeSpeed", 1.35, 0.5, 2.0);
    static final ModConfigSpec.BooleanValue VITAL = CFG.define("lethalVitals", true);
    private static final ModConfigSpec SPEC = CFG.build();

    public Trails(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
        TraceNetwork.register(bus);
        var events = NeoForge.EVENT_BUS;
        events.addListener(HuntLoop::start);
        events.addListener(HuntLoop::stop);
        events.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) HuntLoop.leave(p);
        });
        events.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) HuntLoop.leave(p);
        });
        events.addListener(PlayerEvent.Clone.class, event -> {
            if (event.getOriginal() instanceof net.minecraft.server.level.ServerPlayer p) HuntLoop.leave(p);
        });
        events.addListener(HuntLoop::tick);
        events.addListener(EventPriority.LOW, HuntLoop::inspect);
        events.addListener(EventPriority.LOWEST, Shots::impact);
        events.addListener(EventPriority.LOWEST, Shots::incoming);
        events.addListener(Shots::after);
    }

    public static boolean enabled(Level level) {
        return !level.isClientSide() && ACTIVE.get() && WORLDS.get().contains(level.dimension().location().toString());
    }
}
