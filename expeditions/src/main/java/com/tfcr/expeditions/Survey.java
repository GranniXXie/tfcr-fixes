package com.tfcr.expeditions;

import com.tfcr.tfcrfixes.arrival.ArrivalCities;
import java.util.Map;
import java.util.WeakHashMap;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.tfcr.expeditions.Expeditions.text;

/** The itinerary belongs to this player in this save. The physical log holds no progress. */
final class Survey {
    static final String KEY = "tfcr_expeditions.yakutsk_v1";
    static final String[] MILESTONES = {"dispatch", "basin", "reading", "watch", "morning", "home"};
    static final int MIN_TRIP = 2000, REGION = 224, HOME = 96, COLD = -10, WATCH = 60;
    private static final Map<MinecraftServer, BlockPos> SITES = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> STREAK = new WeakHashMap<>();

    static BlockPos site(MinecraftServer server) {
        return SITES.computeIfAbsent(server, s -> {
            for (var city : ArrivalCities.active()) {
                if (city.id().endsWith(":yakutsk")) return new BlockPos(city.x(), 0, city.z());
            }
            return null;
        });
    }

    static boolean inPlay(ServerPlayer p) {
        return !(p instanceof FakePlayer) && p.isAlive() && p.gameMode.getGameModeForPlayer() == net.minecraft.world.level.GameType.SURVIVAL
            && p.level().dimension() == Level.OVERWORLD;
    }

    static CompoundTag record(Player player, String key) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(key);
    }

    static void save(ServerPlayer p, String key, CompoundTag record) {
        var root = p.getPersistentData();
        var tag = root.getCompound(Player.PERSISTED_NBT_TAG);
        tag.put(key, record);
        root.put(Player.PERSISTED_NBT_TAG, tag);
    }

    static void award(ServerPlayer p, String key) {
        var task = p.server.getAdvancements().get(Expeditions.id(key));
        if (task != null && !p.getAdvancements().getOrStartProgress(task).isDone())
            p.getAdvancements().award(task, "record");
    }

    static boolean hasLog(ServerPlayer p) {
        for (var stack : p.getInventory().items) if (stack.is(Expeditions.LOG.get())) return true;
        return p.isHolding(Expeditions.LOG.get());
    }

    static int range(BlockPos a, BlockPos b) {
        return (int)Math.ceil(Math.hypot((long)a.getX() - b.getX(), (long)a.getZ() - b.getZ()));
    }

    static int hour() { return ICalendar.getHourOfDay(Calendars.SERVER.getCalendarTicks()); }
    static float temperature(ServerPlayer p) {
        return Climate.get(p.level()).getInstantTemperature(p.level(), p.blockPosition());
    }

    static boolean ground(ServerPlayer p) {
        if (p.isPassenger() || p.isInWater() || p.isFallFlying() || p.getAbilities().flying) return false;
        if (p.onGround()) return true;
        // While a player stands still the movement flag can be cleared during the server tick.
        // Check just the sole of the boots, never walls, and never load a missing chunk.
        if (p.getDeltaMovement().y > 0.001 || !p.level().hasChunkAt(p.blockPosition())) return false;
        var box = p.getBoundingBox();
        var sole = new net.minecraft.world.phys.AABB(box.minX + .01, box.minY - .01, box.minZ + .01,
            box.maxX - .01, box.minY, box.maxZ - .01);
        return p.level().getBlockCollisions(p, sole).iterator().hasNext();
    }

    static boolean outdoors(ServerPlayer p) {
        return ground(p) && p.level().canSeeSky(p.blockPosition().above());
    }

    // The client can only open a readout. Stages and conditions are computed here.
    static CompoundTag observe(ServerPlayer p, boolean opened) {
        if (!inPlay(p)) {
            STREAK.remove(p);
            if (opened) p.displayClientMessage(text("survival"), true);
            return null;
        }
        var record = record(p, KEY);
        int stage = record.getInt("stage");
        if (!opened && (stage < 1 || stage > 5 || !hasLog(p))) {
            STREAK.remove(p);
            return null;
        }
        var site = site(p.server);
        if (site == null) {
            if (opened) p.displayClientMessage(text("no_site"), true);
            return null;
        }
        var here = p.blockPosition();
        var home = BlockPos.of(record.getLong("home"));
        int distance = range(here,site);
        boolean near = distance <= REGION;
        int hour = hour();
        boolean night = hour >= 20 || hour < 5;
        boolean morning = hour >= 6 && hour < 18;
        Outfit kit = opened || (near && stage == 2) ? Outfit.inspect(p) : null;
        int camp = (opened || near && stage == 3) && ground(p) ? Camp.inspect(p.serverLevel(),here) : 0;
        int count = STREAK.getOrDefault(p, 0);
        float temp = opened || stage == 2 && near ? temperature(p) : 0;
        boolean advance = false;
        switch (stage) {
            case 0 -> {
                if (opened && p.isShiftKeyDown() && kit.ready() && distance >= MIN_TRIP && ground(p)) {
                    home = here;
                    record.putLong("home", home.asLong());
                    record.putLong("start", Calendars.SERVER.getTotalCalendarDays());
                    advance = true;
                }
            }
            case 1 -> advance = near && ground(p);
            case 2 -> {
                if (near && night && outdoors(p) && kit.thermometer() && Float.isFinite(temp) && temp <= COLD) {
                    record.putInt("reading", Math.round(temp * 10));
                    record.putInt("hour", hour);
                    record.putLong("sample", here.asLong());
                    record.putLong("date", Calendars.SERVER.getTotalCalendarDays());
                    advance = true;
                }
            }
            case 3 -> {
                if (!opened) {
                    count = near && night && camp == Camp.READY && Outfit.worn(p) >= 2 ? count + 1 : 0;
                    if (count > 0 && count % 15 == 0 && count < WATCH)
                        p.displayClientMessage(text("holding", count, WATCH), true);
                    if (count == 0 && STREAK.containsKey(p)) p.displayClientMessage(text("lost"), true);
                    if (count > 0) STREAK.put(p,count);
                    else STREAK.remove(p);
                    if (count >= WATCH) {
                        STREAK.remove(p);
                        record.putLong("camp", here.asLong());
                        advance = true;
                    }
                }
            }
            case 4 -> advance = near && morning && outdoors(p);
            case 5 -> {
                if (range(here,home) <= HOME && ground(p) && opened && p.isShiftKeyDown()) {
                    record.putLong("elapsed", Math.max(0L, Calendars.SERVER.getTotalCalendarDays() - record.getLong("start")));
                    advance = true;
                }
            }
        }
        if (advance) {
            record.putInt("stage", ++stage);
            save(p, KEY, record);
            award(p, "yakutsk/" + MILESTONES[stage-1]);
            p.displayClientMessage(text("stamp", text("yak.title." + (stage-1))), true);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN,
                net.minecraft.sounds.SoundSource.PLAYERS, .8f, .82f + stage * .07f);
        }
        if (!opened) return null;
        // Also repair legitimately reset advancement criteria on a journal re-read.
        for (int i = 0; i < Math.min(stage, MILESTONES.length); i++)
            award(p, "yakutsk/" + MILESTONES[i]);
        CompoundTag view = record.copy();
        view.putInt("trip", distance);
        view.putLong("site", site.asLong());
        view.putInt("return", range(here,home));
        view.putInt("temperature", Math.round(temp * 10));
        view.putInt("clock", hour);
        view.putInt("layers", kit.layers());
        view.putInt("portions", kit.portions());
        view.putBoolean("thermometer", kit.thermometer());
        view.putBoolean("tinder", kit.tinder());
        view.putInt("room", camp);
        view.putInt("progress", count);
        view.putBoolean("ground", ground(p));
        view.putBoolean("sky", outdoors(p));
        return view;
    }

    private Survey() {}
}
