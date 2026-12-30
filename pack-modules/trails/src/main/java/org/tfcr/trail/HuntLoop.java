
package org.tfcr.trail;

import java.util.*;
import java.util.concurrent.*;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.tfcr.trail.TrailMath.*;

final class HuntLoop {
    private static final java.util.regex.Pattern SOIL = java.util.regex.Pattern.compile("(dirt|grass|mud|sand|gravel|farmland|clay_grass)/.*");
    private static final Map<ServerLevel, HuntLoop> WORLDS = new IdentityHashMap<>();
    private static ThreadPoolExecutor pool;

    private static final class State {
        Step anchor;
        Observation recent;
        long hurtUntil, nextFlee, hitTick = -1;
        Vec3 hitFrom;
        String hit = "";
    }
    private record Motion(double x, double z, double speed, boolean grass) {}
    private final Map<UUID,Motion> motion = new HashMap<>();
    private final Map<UUID,State> animals = new HashMap<>();
    private final ArrayList<UUID> roster = new ArrayList<>();
    private final ArrayDeque<Sign> signs = new ArrayDeque<>();
    // Never use a player's view from a previous connection, life or dimension.
    // Revisions are server-wide so even an immediate round trip cannot replay a receipt.
    private static long serial;
    private final Map<UUID,View> views = new HashMap<>();

    private static final class View {
        final ServerPlayer owner;
        final LinkedHashMap<Long,List<Sign>> pending = new LinkedHashMap<>();
        final Set<Sign> visible = Collections.newSetFromMap(new IdentityHashMap<>());

        View(ServerPlayer owner) { this.owner = owner; }

        void sent(long revision, List<Sign> batch) {
            // No reply may grow this queue without bound.
            if (pending.size() >= 4) pending.pollFirstEntry();
            pending.put(revision, batch);
        }

        void accept(long revision, BitSet mask) {
            var batch = pending.get(revision);
            if (batch == null || mask.length() > batch.size()) return;
            visible.clear();
            for (int i = mask.nextSetBit(0); i >= 0; i = mask.nextSetBit(i+1)) visible.add(batch.get(i));
            pending.keySet().removeIf(key -> key <= revision);
        }
    }

    static void leave(ServerPlayer player) {
        for (var loop : WORLDS.values()) {
            var v = loop.views.get(player.getUUID());
            if (v != null && v.owner == player) loop.views.remove(player.getUUID());
        }
    }

    static void confirm(ServerPlayer player, long revision, BitSet accepted) {
        HuntLoop loop = WORLDS.get(player.level());
        if (loop == null) return;
        View v = loop.views.get(player.getUUID());
        if (v != null && v.owner == player) v.accept(revision, accepted);
    }
    private int cursor;
    private long nextScan, nextSync;
    private Future<List<Result>> pending;

    static void start(ServerStartingEvent event) {
        WORLDS.clear();
        Shots.clear();
        pool = new ThreadPoolExecutor(1,1,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(8), job -> {
            Thread t = new Thread(job,"TFCR Trails calculation");
            t.setDaemon(true);
            return t;
        });
        pool.allowCoreThreadTimeOut(true);
    }

    static void stop(ServerStoppedEvent event) {
        if (pool != null) pool.shutdownNow();
        pool = null;
        Shots.clear();
        WORLDS.clear();
    }

    static String species(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
    }
    static boolean huntable(LivingEntity e) {
        if (!(e instanceof PathfinderMob) || e.isRemoved() || e.isInvulnerable()
            || e.isPassenger() || e.isVehicle()) return false;
        return switch (species(e)) {
            case "tfc:deer","tfc:caribou","tfc:bongo","tfc:gazelle","tfc:grouse",
                 "tfc:pheasant","tfc:turkey","tfc:peafowl","tfc:bison","tfc:boar",
                 "tfc:moose","tfc:wildebeest" -> !e.getPersistentData().contains("lac_stage");
            default -> false;
        };
    }

    static void wound(LivingEntity animal, String hit, boolean survives, Vec3 source) {
        if (!(animal.level() instanceof ServerLevel level)) return;
        HuntLoop loop = WORLDS.computeIfAbsent(level, k -> new HuntLoop());
        State state = loop.animals.computeIfAbsent(animal.getUUID(), k -> new State());
        state.hit = hit;
        if (survives) {
            // Keep where danger came from, without tracking a hunter through walls.
            state.hitFrom = source;
            state.hitTick = level.getGameTime();
            state.hurtUntil = state.hitTick + Trails.BLEED.get();
            state.nextFlee = 0;
        }
    }

    static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        Shots.clear();
        if (pool == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            if (!Trails.enabled(level) || level.players().isEmpty()) {
                HuntLoop old = WORLDS.remove(level);
                if (old != null) old.clear(level);
                continue;
            }
            WORLDS.computeIfAbsent(level,k -> new HuntLoop()).advance(level);
        }
        WORLDS.keySet().removeIf(level -> server.getLevel(level.dimension()) != level);
    }

    private void clear(ServerLevel level) {
        if (pending != null) pending.cancel(false);
        for (var player : level.players()) {
            if (views.containsKey(player.getUUID())) TraceNetwork.send(player,List.of());
        }
    }

    private static boolean covered(BlockState b) {
        if (b.is(BlockTags.LEAVES) || b.is(Blocks.TALL_GRASS) || b.is(Blocks.LARGE_FERN)
            || b.is(Blocks.FERN) || b.is(Blocks.SWEET_BERRY_BUSH)) return true;
        var id = BuiltInRegistries.BLOCK.getKey(b.getBlock());
        if (!id.getNamespace().equals("tfc")) return false;
        String path = id.getPath();
        return path.startsWith("plant/") && (path.contains("tall_grass") || path.contains("fern")
            || path.contains("pampas") || path.contains("tall_fescue") || path.contains("cattail"));
    }

    private void advance(ServerLevel level) {
        long now = level.getGameTime();
        int radius = Trails.RANGE.get(), interval = Trails.PERIOD.get();
        List<ServerPlayer> people = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()
            && !p.isCreative() && level.hasChunkAt(p.blockPosition())).toList();
        if (people.isEmpty()) {
            clear(level);
            WORLDS.remove(level);
            return;
        }
        motion.keySet().removeIf(id -> !(level.getPlayerByUUID(id) instanceof ServerPlayer p)
            || !people.contains(p));
        for (ServerPlayer p : people) {
            UUID id = p.getUUID();
            Motion prior = motion.get(id);
            double speed = prior == null ? 0 : Perception.smoothSpeed(prior.speed,
                Math.hypot(p.getX()-prior.x, p.getZ()-prior.z));
            BlockPos pos = p.blockPosition();
            boolean grass = covered(level.getBlockState(pos)) || covered(level.getBlockState(pos.above()));
            motion.put(id,new Motion(p.getX(),p.getZ(),speed,grass));
        }
        // Never block the server if a calculation spans two ticks.
        if (pending != null && pending.isDone()) {
            try {
                apply(level,now,pending.get());
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException error) {
                com.mojang.logging.LogUtils.getLogger().error("Discarding failed TFCR trail observation",error.getCause());
            } finally {
                pending = null;
            }
        }
        if (now >= nextScan) {
            nextScan = now + Trails.SCAN.get();
            Set<UUID> seen = new LinkedHashSet<>();
            for (ServerPlayer p : people) {
                for (var mob : level.getEntitiesOfClass(PathfinderMob.class,p.getBoundingBox().inflate(radius),
                        e -> e.isAlive() && huntable(e) && p.distanceToSqr(e) <= radius*radius)) {
                    seen.add(mob.getUUID());
                }
            }
            roster.clear();
            roster.addAll(seen);
            animals.entrySet().removeIf(entry -> {
                UUID id = entry.getKey();
                if (seen.contains(id)) return false;
                if (!(level.getEntity(id) instanceof LivingEntity e)) return true;
                if (e.getPersistentData().contains("lac_stage"))
                    return people.stream().noneMatch(p -> p.distanceToSqr(e)<=radius*radius);
                State history = entry.getValue();
                if (!e.isAlive() || history.hurtUntil <= now) return true;
                // Offscreen wounds retain their absolute expiry, never a simulated path.
                history.anchor = null;
                history.recent = null;
                return false;
            });
            if (cursor >= roster.size()) cursor = 0;
        }
        if (now >= nextSync) {
            nextSync = now + Trails.SEND.get();
            signs.removeIf(s -> s.end() <= now);
            sync(level,now);
        }
        if (pending != null || roster.isEmpty()) return;
        int capacity = Math.min(Trails.BUDGET.get(),Math.ceilDiv(roster.size(),interval));
        List<Animal> snaps = new ArrayList<>(capacity);
        for (int i=0; i<capacity; i++) {
            UUID id = roster.get(cursor++);
            if (cursor >= roster.size()) cursor = 0;
            if (!(level.getEntity(id) instanceof PathfinderMob mob) || !mob.isAlive() || !huntable(mob)
                || !level.hasChunkAt(mob.blockPosition())) continue;
            State state = animals.computeIfAbsent(id, k -> new State());
            Observation before = state.recent;
            long elapsed = before == null ? interval : now-before.tick();
            if (elapsed < interval) continue;
            Animal snap = collect(level,people,mob,state,radius,now,(int)Math.min(32,elapsed));
            if (snap != null) snaps.add(snap);
        }
        if (snaps.isEmpty()) return;
        // Capture all config and data before dispatch. No callback captures this, level or mob.
        var rules = new Tuning(Trails.LIFE.get(),Trails.RETAIN.get(),Trails.PRINT.get(),
            Trails.BLOOD.get(),Trails.FEAR.get());
        var immutable = List.copyOf(snaps);
        try {
            pending = pool.submit(() -> TrailMath.solve(now,rules,immutable));
        } catch (RejectedExecutionException busy) {
            // Saturated pool or a world is closing. Drop this observation, never run it on the tick thread.
        }
    }

    private Animal collect(ServerLevel world, List<ServerPlayer> players, PathfinderMob mob, State old,
                           int range, long now, int elapsed) {
        BlockPos pos = mob.blockPosition();
        var wind = Climate.get(world).getWind(world,pos);
        double face = Math.toRadians(mob.getYHeadRot());
        boolean rain = world.isRainingAt(pos);
        var observers = new ArrayList<Target>();
        for (ServerPlayer p : players) {
            if (p.distanceToSqr(mob) > range*range) continue;
            Motion m = motion.get(p.getUUID());
            double vis = Trails.SIGHT.get();
            if (world.getMaxLocalRawBrightness(p.blockPosition()) < 7) vis *= 0.55;
            if (p.isInvisible()) vis *= 0.1;
            // The largest species sight radius is 28, extended by 25% when sprinting.
            double maximum = (p.isSprinting() ? 35 : 28) * vis;
            boolean los = mob.distanceToSqr(p) <= maximum*maximum && mob.hasLineOfSight(p);
            var sample = new Perception.Sample(p.getX()-mob.getX(),p.getY()-mob.getY(),p.getZ()-mob.getZ(),
                -Math.sin(face),Math.cos(face),wind.x,wind.y,m.speed,los,p.isShiftKeyDown(),
                p.isSprinting(),m.grass,rain,false,vis,Trails.HEAR.get(),Trails.SCENT.get());
            observers.add(new Target(p.getUUID(),sample));
        }
        if (observers.isEmpty()) return null;
        boolean bleeding = old.hurtUntil > now;
        Surface ground = null;
        if (old.anchor != null && !mob.isInWater() && !mob.isInLava()
            && Math.hypot(mob.getX()-old.anchor.x(),mob.getZ()-old.anchor.z())
                >= (bleeding ? Trails.BLOOD.get() : Trails.PRINT.get())) {
            ground = surface(world, mob, rain);
        }
        return new Animal(mob.getUUID(),species(mob),mob.getX(),mob.getZ(),old.anchor,ground,bleeding,
            old.recent == null ? 0 : old.recent.alert(),elapsed,List.copyOf(observers));
    }

    private static Surface surface(ServerLevel world, PathfinderMob mob, boolean rain) {
        BlockPos here = mob.blockPosition();
        for (int dy=0;dy>=-1;dy--) {
            var at = here.offset(0,dy,0);
            var b = world.getBlockState(at);
            if (b.isAir() || !b.getFluidState().isEmpty()) continue;
            boolean snow = isSnow(b);
            if (!snow && !isSoil(b)) continue;
            var shape = b.getShape(world,at);
            if (shape.isEmpty()) continue;
            double top = at.getY()+shape.max(Direction.Axis.Y);
            if (Math.abs(mob.getY()-top) <= 0.26)
                return new Surface(mob.getX(),top,mob.getZ(),snow,rain && !snow);
        }
        return null;
    }

    private static boolean isSnow(BlockState b) {
        var id = BuiltInRegistries.BLOCK.getKey(b.getBlock());
        return b.is(BlockTags.SNOW) || b.is(Blocks.SNOW_BLOCK)
            || (id.getNamespace().equals("tfc") && id.getPath().startsWith("snow"));
    }

    private static boolean isSoil(BlockState b) {
        var id = BuiltInRegistries.BLOCK.getKey(b.getBlock());
        return b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(Blocks.MUD)
            || b.is(Blocks.GRAVEL) || (id.getNamespace().equals("tfc") && SOIL.matcher(id.getPath()).matches());
    }

    private record Escape(PathfinderMob mob, State state, Vec3 from) {}

    private void apply(ServerLevel level, long now, List<Result> results) {
        var waiting = new ArrayList<Escape>();
        int range = Trails.RANGE.get();
        for (Result result : results) {
            if (now-result.observation().tick() > 4 || !(level.getEntity(result.id()) instanceof PathfinderMob mob)
                || !mob.isAlive() || !huntable(mob)) continue;
            State state = animals.get(result.id());
            if (state == null || state.hitTick > result.observation().tick()) continue;
            if (!result.current(id -> motion.containsKey(id) && level.getPlayerByUUID(id) instanceof ServerPlayer p
                && p.distanceToSqr(mob) <= range*range)) continue;
            state.anchor = result.step();
            state.recent = result.observation();
            if (result.mark()!=null) {
                signs.addLast(result.mark());
                while (signs.size() > Trails.MAX_SIGNS.get()) signs.removeFirst();
            }
            Vec3 from = null;
            if (state.hurtUntil > now) from = state.hitFrom;
            else if (state.recent.flee() && result.closestThreat()!=null
                && level.getPlayerByUUID(result.closestThreat()) instanceof ServerPlayer player) from = player.position();
            if (from!=null && !mob.isNoAi() && !mob.isLeashed() && now >= state.nextFlee && mob.getTarget()==null)
                waiting.add(new Escape(mob,state,from));
        }
        TrailMath.oldestFirst(waiting,e -> e.state.nextFlee);
        int paths = 0;
        for (Escape e : waiting) {
            PathfinderMob mob = e.mob;
            if (!level.hasChunksAt(mob.blockPosition().offset(-14,-5,-14),mob.blockPosition().offset(14,5,14))) continue;
            e.state.nextFlee = now + Trails.COOLDOWN.get();
            Vec3 goal = DefaultRandomPos.getPosAway(mob,10,4,e.from);
            if (goal != null) mob.getNavigation().moveTo(goal.x,goal.y,goal.z,Trails.RUN.get());
            if (++paths == 3) break;
        }
    }

    private void sync(ServerLevel level,long now) {
        int normal = Trails.DIST.get(), snow = Trails.SNOW_DIST.get();
        views.entrySet().removeIf(e -> level.getPlayerByUUID(e.getKey()) != e.getValue().owner);
        for (var p : level.players()) {
            var display = new ArrayList<TraceNetwork.Mark>();
            var batch = new ArrayList<Sign>();
            if (!p.isSpectator()) {
                var recent = signs.descendingIterator();
                while (recent.hasNext() && display.size()<TraceNetwork.LIMIT) {
                    Sign s = recent.next();
                    int r = s.snow() ? snow : normal;
                    if (s.distance2(p.getX(),p.getY(),p.getZ()) > r*r) continue;
                    batch.add(s);
                    display.add(new TraceNetwork.Mark(s.x(),s.y(),s.z(),s.yaw(),s.style(),
                        s.blood(),s.snow(),1f-0.19f*s.stage(now)));
                }
            }
            if (display.isEmpty()) {
                if (views.remove(p.getUUID()) != null) TraceNetwork.send(p,List.of());
                continue;
            }
            View v = views.computeIfAbsent(p.getUUID(), ignored -> new View(p));
            long revision = ++serial;
            v.sent(revision, batch);
            TraceNetwork.send(p,revision,display);
        }
    }

    static void inspect(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand()!=InteractionHand.MAIN_HAND ||
            !p.getMainHandItem().isEmpty() || !p.isShiftKeyDown() || p.isSpectator()
            || !p.canInteractWithBlock(event.getPos(),0) || !Trails.enabled(p.level())) return;
        HuntLoop here = WORLDS.get(p.level());
        if (here == null || event.getFace() != Direction.UP) return;
        var ground = p.level().getBlockState(event.getPos());
        if (!ground.getFluidState().isEmpty() || (!isSnow(ground) && !isSoil(ground))) return;
        Vec3 point = event.getHitVec().getLocation();
        long now = p.level().getGameTime();
        View view = here.views.get(p.getUUID());
        if (view == null || view.owner != p || view.visible.isEmpty()) return;
        // Intersect with the live journal so expiry and eviction still apply.
        Sign match = TrailMath.pick(here.signs, point.x, point.y, point.z, now, view.visible);
        if (match == null) return;
        // Recheck the claimed top face against the first visible surface from the server's eye position.
        var hit = p.level().clip(new ClipContext(p.getEyePosition(), point.add(0, -.001, 0),
            ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP
            || !hit.getBlockPos().equals(event.getPos()) || hit.getLocation().distanceToSqr(point) > .0001) return;
        String direction = Direction.fromYRot(match.yaw()).getName();
        var type = Component.translatable("entity."+match.species().replace(':','.'));
        var size = Component.translatable("tfcr_trails.size."+match.style());
        var age = Component.translatable("tfcr_trails.age."+match.stage(now));
        var dir = Component.translatable("tfcr_trails.dir."+direction);
        p.displayClientMessage(Component.translatable(match.blood()?"tfcr_trails.blood":"tfcr_trails.track",
            type,size,dir,age),true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    // Read-only journal projection. All three accessors run on the server thread.
    static List<Sign> marks(ServerLevel level,UUID mob) {
        HuntLoop loop=WORLDS.get(level);
        if(loop==null) return List.of();
        return loop.signs.stream().filter(s->s.animal().equals(mob)&&s.end()>level.getGameTime()).toList();
    }
    static Observation sense(Entity mob) {
        HuntLoop loop=WORLDS.get(mob.level());
        State s=loop == null?null:loop.animals.get(mob.getUUID());
        return s==null?null:s.recent;
    }
    static String lastHit(Entity mob) {
        HuntLoop loop=WORLDS.get(mob.level());
        State s=loop==null?null:loop.animals.get(mob.getUUID());
        return s==null?"":s.hit;
    }
}
