package com.tfcr.expeditions;

import com.tfcr.tfcrfixes.arrival.ArrivalCities;
import java.util.Map;
import java.util.Optional;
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

/** A single personal arrival challenge, plus shared helpers for the Ice Age log. */
final class Survey {
    static final int REGION = 224;
    private static final Map<MinecraftServer, Optional<BlockPos>> SITES = new WeakHashMap<>();

    static BlockPos site(MinecraftServer server) {
        return SITES.computeIfAbsent(server, s -> ArrivalCities.active().stream()
                .filter(city -> city.id().endsWith(":yakutsk"))
                .findFirst().map(city -> new BlockPos(city.x(), 0, city.z()))).orElse(null);
    }

    static void visit(ServerPlayer p) {
        if (!inPlay(p)) return;
        BlockPos town = site(p.server);
        if (town == null || range(p.blockPosition(), town) > REGION) return;
        var goal = p.server.getAdvancements().get(Expeditions.id("yakutsk/visit"));
        if (goal != null && !p.getAdvancements().getOrStartProgress(goal).isDone() && ground(p)) {
            p.getAdvancements().award(goal, "record");
        }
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
}
