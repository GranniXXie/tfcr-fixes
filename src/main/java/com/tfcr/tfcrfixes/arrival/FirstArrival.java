package com.tfcr.tfcrfixes.arrival;

import com.mojang.logging.LogUtils;
import com.tfcr.tfcrfixes.TFCRFixes;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import net.yazloysasha.tfcrealworld.util.registry.ContinentNoiseRegistry;
import net.yazloysasha.tfcrealworld.world.noise.png.PNGContinentNoise.ContinentBand;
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
import net.minecraft.server.level.TicketType;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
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
    private static final ArrayDeque<Search> active = new ArrayDeque<>();
    private static final int TIMEOUT = 20 * 120;
    private static final TicketType<UUID> ARRIVAL = TicketType.create("tfcr_arrival", UUID::compareTo, TIMEOUT + 1);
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

    private record Invitation(ServerPlayer player, int at, java.util.Set<String> failed) {
        Invitation(ServerPlayer player, int at) {
            this(player, at, new java.util.HashSet<>());
        }
    }
    // Only an unsuccessful search may return the original first-login invitation.
    // Never extend its deadline, reset persisted eligibility or re-open after travel.
    private static void requestAgain(Invitation invitation, String city) {
        var p = invitation.player();
        if (!eligible(p)) return;
        if (p.server.getTickCount() - invitation.at() >= 20 * 600) {
            p.sendSystemMessage(Component.translatable("tfcr.arrival.expired"));
            return;
        }
        invitation.failed().add(city);
        open.put(p.getUUID(), invitation);
        p.sendSystemMessage(Component.translatable("tfcr.arrival.retry"));
        PacketDistributor.sendToPlayer(p, new Offer(true));
    }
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
        active.removeIf(q -> {
            if (q.player != event.getEntity()) return false;
            q.release();
            return true;
        });
    }
    private static void stop(ServerStoppedEvent event) {
        open.clear();
        queue.clear();
        active.clear();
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
        if (tick % 60 == 0) {
            for (Search pending : queue) pending.notifyPlayer();
            for (Search pending : active) pending.notifyPlayer();
        }
        // getChunkFuture on the main thread pumps a managed wait. Instead
        // request a bounded ticket and check readiness on subsequent ticks.
        for (int n = active.size(); n > 0; n--) {
            Search search = active.removeFirst();
            try {
                if (search.pending()) active.addLast(search);
                else search.release();
            } catch (RuntimeException error) {
                search.release();
                LOG.warn("Could not load arrival area for {}", search.city.id(), error);
                if (eligible(search.player)) search.unavailable();
            }
        }
        if (active.size() < MAX_JOBS && !queue.isEmpty() && tick % 3 == 0) {
            Search search = queue.removeFirst();
            if (eligible(search.player)) active.addLast(search);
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
            if (inv.failed().contains(ref)) {
                requestAgain(inv, ref);
                return;
            }
            queue.addLast(new Search(inv, city));
            p.sendSystemMessage(Component.translatable("tfcr.arrival.searching"));
            return;
        }
        p.sendSystemMessage(Component.translatable("tfcr.arrival.unavailable"));
    }

    private static final class Search {
        final Invitation invitation;
        final ServerPlayer player;
        final ArrivalCities.City city;
        final List<ShoreSearch.Offset> probes;
        final int deadline;
        final long started = System.nanoTime();
        final ServerLevel level;
        int step;
        ChunkPos requested;
        int radius;
        boolean notified;

        Search(Invitation invitation, ArrivalCities.City city) {
            this.invitation = invitation;
            this.player = invitation.player();
            this.city = city;
            // Real World maps use TFC region coordinates (128 blocks per grid unit).
            // This lookup is only a hint. A different generator may have no map at all.
            var map = ContinentNoiseRegistry.any();
            this.probes = ShoreSearch.order(city.x(), city.z(), map == null ? null : (x, z) -> {
                var band = map.bandAtGridHard(x / 128.0, z / 128.0);
                return band == ContinentBand.LAND || band == ContinentBand.ISLAND;
            });
            this.level = player.serverLevel();
            this.deadline = player.server.getTickCount() + TIMEOUT;
        }
        void notifyPlayer() {
            long seconds = (System.nanoTime() - started) / 1_000_000_000L;
            if (seconds >= 3 && eligible(player)) {
                notified = true;
                player.displayClientMessage(Component.translatable("tfcr.arrival.scanning", seconds), true);
            }
        }
        void release() {
            if (requested != null) {
                level.getChunkSource().removeRegionTicket(ARRIVAL, requested, radius, player.getUUID());
                requested = null;
            }
        }
        void request(ChunkPos pos, int distance) {
            level.getChunkSource().addRegionTicket(ARRIVAL, pos, distance, player.getUUID());
            release();
            requested = pos;
            radius = distance;
        }
        void unavailable() {
            if (notified) player.displayClientMessage(Component.empty(), true);
            player.sendSystemMessage(Component.translatable("tfcr.arrival.unavailable"));
        }
        void noLanding() {
            if (notified) player.displayClientMessage(Component.empty(), true);
            requestAgain(invitation, city.id());
        }
        boolean pending() {
            if (!eligible(player) || player.serverLevel() != level) return false;
            if (player.server.getTickCount() - deadline > 0) {
                noLanding();
                return false;
            }
            if (requested == null) return next();
            var source = level.getChunkSource();
            ChunkAccess chunk = source.getChunkNow(requested.x, requested.z);
            if (chunk == null) return true;
            if (radius > 0) {
                // Make the first few steps safe, even on the edge of a chunk.
                for (int x = -1; x <= 1; ++x)
                    for (int z = -1; z <= 1; ++z)
                        if (source.getChunkNow(requested.x + x, requested.z + z) == null) return true;
            }
            Landing landing = safeSpot(level, chunk, city.x(), city.z());
            if (landing == null) return next();
            if (radius == 0) {
                request(requested, 1);
                return true;
            }
            BlockPos pos = landing.feet();
            float yaw = landing.facing().toYRot();
            player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
            if (!player.blockPosition().equals(pos)) {
                unavailable();
                return false;
            }
            // The same-level six-argument teleport only sends the position.
            // Transfer tracking now and bridge the nine ready chunks until
            // the player's own tickets have propagated, even during a slow client load.
            source.addRegionTicket(TicketType.POST_TELEPORT, requested, 1, player.getId());
            source.move(player);
            player.connection.resetPosition();
            player.setDeltaMovement(0, 0, 0);
            player.fallDistance = 0;
            player.setRespawnPosition(Level.OVERWORLD, pos, yaw, true, false);
            if (notified) player.displayClientMessage(Component.empty(), true);
            player.sendSystemMessage(Component.translatable("tfcr.arrival.done"));
            return false;
        }
        boolean next() {
            while (step < probes.size()) {
                var offset = probes.get(step++);
                ChunkPos pos = new ChunkPos((city.x() >> 4) + offset.x(), (city.z() >> 4) + offset.z());
                if (!level.getWorldBorder().isWithinBounds(pos)) continue;
                request(pos, 0);
                return true;
            }
            noLanding();
            return false;
        }
    }

    private record Landing(BlockPos feet, Direction facing) {}

    // Never trigger an adjacent chunk load while testing a potential landing.
    private static boolean clear(ChunkAccess chunk, BlockPos feet) {
        return chunk.getBlockState(feet).isAir() && chunk.getBlockState(feet.above()).isAir();
    }
    private static boolean solid(ChunkAccess chunk, BlockPos pos) {
        var state = chunk.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.isFaceSturdy(chunk, pos, Direction.UP)
            && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.hasBlockEntity()
            && !state.is(Blocks.MAGMA_BLOCK) && !state.is(Blocks.CACTUS) && !state.is(Blocks.POWDER_SNOW)
            // The top of a floating iceberg can be a full, perfectly flat floor.
            && !state.is(BlockTags.ICE) && !state.is(Blocks.PACKED_ICE) && !state.is(Blocks.BLUE_ICE)
            && !state.is(net.dries007.tfc.common.blocks.TFCBlocks.SEA_ICE.get())
            && !state.is(Blocks.MANGROVE_ROOTS)
            && !state.is(net.dries007.tfc.common.blocks.TFCBlocks.TREE_ROOTS.get());
    }
    private static Landing safeSpot(ServerLevel level, ChunkAccess chunk, int tx, int tz) {
        Landing best = null;
        double bestScore = Double.MAX_VALUE;
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int x = x0 + 1; x < x0 + 15; ++x) {
            for (int z = z0 + 1; z < z0 + 15; ++z) {
                double d = (double)(x - tx) * (x - tx) + (double)(z - tz) * (z - tz);
                if (d >= bestScore) continue;
                int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                var ground = new BlockPos(x, y, z);
                if (y <= level.getMinBuildHeight() || y + 2 >= level.getMaxBuildHeight()
                    || !level.getWorldBorder().isWithinBounds(ground)
                    || level.getWorldBorder().getDistanceToBorder(x + .5, z + .5) < 2.0) continue;
                BlockPos feet = ground.above();
                if (!solid(chunk, ground) || !clear(chunk, feet)) continue;
                int exits = 0, longest = 0;
                Direction facing = null;
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos next = feet.relative(dir);
                    if (!clear(chunk, next) || !solid(chunk, next.below())) continue;
                    exits++;
                    int distance = 1;
                    while (distance < 5) {
                        next = next.relative(dir);
                        if ((next.getX() >> 4) != chunk.getPos().x || (next.getZ() >> 4) != chunk.getPos().z
                            || !clear(chunk, next)) break;
                        distance++;
                    }
                    if (distance > longest) {
                        longest = distance;
                        facing = dir;
                    }
                }
                // Keep a dry first step. Prefer open terrain to spawning face-first into a trunk.
                if (facing == null) continue;
                double score = d + (4 - exits) * 16 + (5 - longest) * 8;
                if (score < bestScore) {
                    bestScore = score;
                    best = new Landing(feet, facing);
                }
            }
        }
        return best;
    }
}
