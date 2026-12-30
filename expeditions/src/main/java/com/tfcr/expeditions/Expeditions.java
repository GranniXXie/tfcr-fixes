package com.tfcr.expeditions;

import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(Expeditions.ID)
public final class Expeditions {
    public static final String ID = "tfcr_expeditions";

    public Expeditions(IEventBus bus) {
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
            event.enqueueWork(() -> { java.util.Objects.requireNonNull(IceAge.RULE); }));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, IceAge::starting);
        NeoForge.EVENT_BUS.addListener(IceAge::stopped);
        NeoForge.EVENT_BUS.addListener(StoryCommands::register);
        NeoForge.EVENT_BUS.addListener(WinterClock::start);
        NeoForge.EVENT_BUS.addListener(WinterClock::tick);
        NeoForge.EVENT_BUS.addListener(Whiteout::food);
        NeoForge.EVENT_BUS.addListener(Expeditions::login);
        NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
                if (e.getEntity() instanceof ServerPlayer p && IceAge.active(p.server)) { Winter.leave(p); Crossing.leave(p); }
            });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, MoonPlot::interact);
        if (FMLEnvironment.dist == Dist.CLIENT) ClientEvents.init();
        bus.addListener(Expeditions::register);
        NeoForge.EVENT_BUS.addListener(Expeditions::tick);
    }

    // Do not load client event signatures when a dedicated server scans this entry point.
    private static final class ClientEvents {
        static void init() {
            NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) ->
                    IceAge.sync(false, WinterClock.NONE));
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    static Component text(String suffix, Object... args) {
        return Component.translatable("expedition." + ID + "." + suffix, args);
    }

    public record Season(boolean winter, long origin) implements CustomPacketPayload {
        static final Type<Season> TYPE = new Type<>(id("world_season"));
        @Override public Type<Season> type() { return TYPE; }
    }

    private static void login(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !(p instanceof net.neoforged.neoforge.common.util.FakePlayer))
            sendSeason(p);
    }

    static void sendSeason(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new Season(IceAge.active(p.server), WinterClock.origin()));
    }

    private static void register(RegisterPayloadHandlersEvent event) {
        var network = event.registrar("4");
        network.playToClient(Season.TYPE, StreamCodec.composite(ByteBufCodecs.BOOL, Season::winter, ByteBufCodecs.VAR_LONG, Season::origin, Season::new),
            (update, ctx) -> IceAge.sync(update.winter(), update.origin()));
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0) {
            if (IceAge.exodus(p.server)) Crossing.touchdown(p);
            return;
        }
        if (IceAge.exodus(p.server)) Crossing.observe(p);
        else Survey.visit(p);
    }
}
