package com.tfcr.tfcrfixes.arrival;

import com.mojang.logging.LogUtils;
import com.tfcr.tfcrfixes.TFCRFixes;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

/** Per-save, per-player welcome. Only a live first-login session can submit a place name. */
public final class FirstArrival {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String SEEN = "tfcr_first_arrival_v1";
    private static final Map<UUID, Invitation> open = new HashMap<>();
    private static final ArrayDeque<Search> queue = new ArrayDeque<>();
    private static int active;
    // Sample whole chunks, then expand over coastlines without blocking the server thread.
    private static final int[][] OFFSETS = {{0,0},{1,0},{-1,0},{0,1},{0,-1},{3,3},{-3,-3},
        {3,-3},{-3,3},{7,0},{-7,0},{0,7},{0,-7},{10,10},{10,-10},{-10,10},{-10,-10}};
    private static final int MAX_JOBS = 2;
    private FirstArrival() {}

    public record Offer(boolean available) implements CustomPacketPayload {
        static final Type<Offer> TYPE = new Type<>(id("arrival_offer"));
        @Override public Type<Offer> type() { return TYPE; }
    }
    public record Choose(String ref) implements CustomPacketPayload {
        static final Type<Choose> TYPE = new Type<>(id("arrival_choice"));
        @Override public Type<Choose> type() { return TYPE; }
    }
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TFCRFixes.MODID, path);
    }
    // Client sets this hook from the physical-client entry point. No screen class on the server.
    public static java.util.function.Consumer<Boolean> showOffer = available -> {};

    public static void register(IEventBus bus) {
        bus.addListener(FirstArrival::network);
        var events = NeoForge.EVENT_BUS;
        events.addListener(FirstArrival::login);
        events.addListener(FirstArrival::logout);
        events.addListener(FirstArrival::tick);
        events.addListener(FirstArrival::stop);
    }
    private static void network(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(Offer.TYPE, StreamCodec.composite(ByteBufCodecs.BOOL, Offer::available, Offer::new),
            (msg, ctx) -> showOffer.accept(msg.available()));
        registrar.playToServer(Choose.TYPE, StreamCodec.composite(ByteBufCodecs.stringUtf8(128),
            Choose::ref, Choose::new), (msg, ctx) -> {
                if (ctx.player() instanceof ServerPlayer player) choose(player, msg.ref());
            });
    }

    private record Invitation(ServerPlayer player, int at) {}
    private static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.level().dimension() != Level.OVERWORLD) return;
        CompoundTag data = p.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(SEEN)) return;
        // Old worlds, old servers and the integrated owner's data must never gain a free relocation.
        var playerFile = p.server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(p.getStringUUID() + ".dat");
        boolean returning = Files.exists(playerFile) || p.getStats().getValue(Stats.CUSTOM.get(Stats.LEAVE_GAME)) > 0
            || p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 0;
        persisted.putBoolean(SEEN, true);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        if (!returning && !p.isSpectator() && !ArrivalCities.active().isEmpty()) {
            open.put(p.getUUID(), new Invitation(p, p.server.getTickCount()));
        }
    }
    private static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        open.computeIfPresent(event.getEntity().getUUID(), (id, inv) -> inv.player() == event.getEntity() ? null : inv);
        queue.removeIf(q -> q.player == event.getEntity());
    }
    private static void stop(ServerStoppedEvent event) {
        open.clear();
        queue.clear();
        active = 0;
    }
    private static boolean eligible(ServerPlayer p) {
        return p.server.getPlayerList().getPlayer(p.getUUID()) == p && p.isAlive() && !p.isRemoved()
            && !p.isSpectator() && p.level().dimension() == Level.OVERWORLD && !p.isPassenger();
    }
    private static void tick(ServerTickEvent.Post event) {
        int tick = event.getServer().getTickCount();
        open.values().removeIf(inv -> {
            int age = tick - inv.at();
            if (!eligible(inv.player()) || age > 20 * 600) {
                if (age > 30 && event.getServer().getPlayerList().getPlayer(inv.player().getUUID()) == inv.player()) {
                    PacketDistributor.sendToPlayer(inv.player(), new Offer(false));
                    inv.player().sendSystemMessage(Component.translatable("tfcr.arrival.expired"));
                }
                return true;
            }
            if (age == 30) PacketDistributor.sendToPlayer(inv.player(), new Offer(true));
            return false;
        });
        // Limit new generation requests across all players, including on a fresh multiplayer world.
        if (active < MAX_JOBS && !queue.isEmpty() && tick % 3 == 0) {
            Search search = queue.removeFirst();
            if (eligible(search.player)) search.next();
        }
    }
    private static void choose(ServerPlayer p, String ref) {
        var inv = open.get(p.getUUID());
        if (inv == null || inv.player() != p || p.server.getTickCount() - inv.at() < 30) return;
        open.remove(p.getUUID());
        if (ref.isEmpty() || !eligible(p)) return;
        // Never accept coordinates, other players, dimensions or commands from the client.
        for (var city : ArrivalCities.active()) {
            if (!city.id().equals(ref)) continue;
            if (!p.serverLevel().getWorldBorder().isWithinBounds(new BlockPos(city.x(), 0, city.z()))) break;
            queue.addLast(new Search(p, city));
            p.sendSystemMessage(Component.translatable("tfcr.arrival.searching"));
            return;
        }
        p.sendSystemMessage(Component.translatable("tfcr.arrival.unavailable"));
    }

    private static final class Search {
        final ServerPlayer player;
        final ArrivalCities.City city;
        final int deadline;
        int step;
        Search(ServerPlayer player, ArrivalCities.City city) {
            this.player = player;
            this.city = city;
            this.deadline = player.server.getTickCount() + 20 * 120;
        }
        void next() {
            ServerLevel level = player.serverLevel();
            if (step == OFFSETS.length || player.server.getTickCount() - deadline > 0) {
                player.sendSystemMessage(Component.translatable("tfcr.arrival.unavailable"));
                return;
            }
            int[] offset = OFFSETS[step++];
            int cx = (city.x() >> 4) + offset[0], cz = (city.z() >> 4) + offset[1];
            if (!level.getWorldBorder().isWithinBounds(new net.minecraft.world.level.ChunkPos(cx, cz))) {
                queue.addLast(this);
                return;
            }
            active++;
            level.getChunkSource().getChunkFuture(cx, cz, ChunkStatus.FULL, true).whenCompleteAsync((result, error) -> {
                active--;
                if (!eligible(player)) return;
                if (error != null || player.server.getTickCount() - deadline > 0) {
                    if (error != null) LOG.warn("Could not load arrival area for {}", city.id(), error);
                    player.sendSystemMessage(Component.translatable("tfcr.arrival.unavailable"));
                    return;
                }
                ChunkAccess chunk = result.orElse(null);
                BlockPos pos = chunk == null ? null : safeSpot(level, chunk, city.x(), city.z());
                if (pos == null) {
                    queue.addLast(this);
                    return;
                }
                player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), 0);
                if (!player.blockPosition().equals(pos)) {
                    player.sendSystemMessage(Component.translatable("tfcr.arrival.unavailable"));
                    return;
                }
                player.setDeltaMovement(0, 0, 0);
                player.fallDistance = 0;
                player.setRespawnPosition(Level.OVERWORLD, pos, player.getYRot(), true, false);
                player.sendSystemMessage(Component.translatable("tfcr.arrival.done"));
            }, level.getServer());
        }
    }

    private static BlockPos safeSpot(ServerLevel level, ChunkAccess chunk, int tx, int tz) {
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int x = x0 + 1; x < x0 + 15; ++x) {
            for (int z = z0 + 1; z < z0 + 15; ++z) {
                double d = (double)(x - tx) * (x - tx) + (double)(z - tz) * (z - tz);
                if (d >= nearest) continue;
                int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                var ground = new BlockPos(x, y, z);
                if (y <= level.getMinBuildHeight() || y + 2 >= level.getMaxBuildHeight()
                    || !level.getWorldBorder().isWithinBounds(ground) || level.getWorldBorder().getDistanceToBorder(x + .5, z + .5) < 1.0) continue;
                var state = chunk.getBlockState(ground);
                if (!state.getFluidState().isEmpty() || !state.isFaceSturdy(level, ground, Direction.UP)
                    || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(Blocks.MAGMA_BLOCK)
                    || state.is(Blocks.CACTUS) || state.is(Blocks.POWDER_SNOW) || state.hasBlockEntity()) continue;
                BlockPos feet = ground.above();
                if (!chunk.getBlockState(feet).isAir() || !chunk.getBlockState(feet.above()).isAir()) continue;
                nearest = d;
                best = feet;
            }
        }
        return best;
    }
}
