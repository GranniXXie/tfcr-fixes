package com.tfcr.expeditions;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import static com.tfcr.expeditions.Expeditions.text;
import static com.tfcr.expeditions.WinterClock.*;

/** Ground contact is recorded independently of the optional preparations. */
final class Crossing {
    private static final String KEY = "tfcr_expeditions.crossing_v1";
    static final String[] GOALS = {"forecast", "hearth", "steel", "oxygen", "orbit", "landing", "sow", "harvest"};
    private static final ResourceLocation MOON = ResourceLocation.parse("rocketnautics:moon");
    private static final ResourceLocation SPACE = ResourceLocation.parse("rocketnautics:deep_space");
    // This spelling is the registry key in Create 6.0.10.
    private static final ResourceLocation AIR = ResourceLocation.parse("create:banktank_air");
    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();
    private static final class Run {
        int shelter, notice = -1;
        boolean loaded;
    }
    static boolean escaped(ServerPlayer player) { return Survey.record(player, KEY).getBoolean("early"); }
    static void leave(ServerPlayer player) { RUNS.remove(player); }

    static String item(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static boolean supplied(ServerPlayer p) {
        if (!item(p.getItemBySlot(EquipmentSlot.HEAD)).equals("rocketnautics:space_helmet")) return false;
        var pack = p.getItemBySlot(EquipmentSlot.CHEST);
        return switch (item(pack)) {
            case "rocketnautics:jetpack" -> {
                var tank = pack.getCapability(Capabilities.FluidHandler.ITEM);
                yield tank != null && tank.getTanks() > 0 && !tank.getFluidInTank(0).isEmpty();
            }
            case "create:copper_backtank", "create:netherite_backtank" -> {
                var key = BuiltInRegistries.DATA_COMPONENT_TYPE.get(AIR);
                yield key != null && pack.get(key) instanceof Number n && n.intValue() > 0;
            }
            default -> false;
        };
    }

    private static boolean steel(ServerPlayer p) {
        for (var stack : p.getInventory().items)
            if (!stack.isEmpty() && item(stack).equals("tfc:metal/ingot/steel")) return true;
        return item(p.getOffhandItem()).equals("tfc:metal/ingot/steel");
    }

    private static void mark(ServerPlayer p, CompoundTag d, int i) {
        int bits = d.getInt("stamps");
        if ((bits & (1 << i)) != 0) return;
        d.putInt("stamps", bits | (1 << i));
        Survey.save(p, KEY, d);
        Survey.award(p, "crossing/" + GOALS[i]);
        p.displayClientMessage(text("stamp", text("last.title." + i)), true);
        p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .8f, .84f + i * .07f);
    }

    private static Component forecast(long tick) {
        return text("last.report", remaining(tick), Math.round(penalty(tick)));
    }

    private static int remaining(long tick) {
        return (int)Math.max(0, (LIMIT - tick + DAY - 1) / DAY);
    }

    // A landing in the last second counts too. Check only players on the Moon.
    static void touchdown(ServerPlayer p) {
        if (p.level().dimension().location().equals(MOON) && elapsed() < LIMIT &&
                !escaped(p) && Survey.ground(p)) observe(p, false);
    }

    // Only a handful of transmissions. Sleeping through one reports the current stage.
    private static void radio(ServerPlayer p, Run run, long tick, boolean safe) {
        if (safe) return;
        long left = LIMIT - tick;
        int phase = left <= 0 ? 9 : left <= 1_000 ? 8 : left <= 6_000 ? 7 : left <= 12_000 ? 6
                : left <= DAY ? 5 : tick >= 324 * DAY ? 4 : tick >= 288 * DAY ? 3
                : tick >= 180 * DAY ? 2 : tick >= 90 * DAY ? 1 : 0;
        if (run.notice == phase) return;
        run.notice = phase;
        if (phase == 9) {
            p.sendSystemMessage(text("last.over"));
        } else if (phase >= 5) {
            p.sendSystemMessage(text("last.call", countdown(tick)));
        } else {
            if (phase > 0) p.sendSystemMessage(text("last.dispatch." + phase));
            p.sendSystemMessage(forecast(tick));
        }
    }

    private static String countdown(long tick) {
        long minutes = (Math.clamp(LIMIT - tick, 0L, DAY) * 60L + 999) / 1000L;
        return minutes / 60 + ":" + (minutes % 60 < 10 ? "0" : "") + minutes % 60;
    }

    static CompoundTag observe(ServerPlayer p, boolean opened) {
        if (p instanceof FakePlayer || !p.isAlive() || p.gameMode.getGameModeForPlayer() != net.minecraft.world.level.GameType.SURVIVAL) {
            if (opened) p.displayClientMessage(text("last.survival"), true);
            leave(p);
            Winter.leave(p);
            return null;
        }
        var dim = p.level().dimension();
        boolean earth = dim == Level.OVERWORLD;
        boolean moon = dim.location().equals(MOON);
        boolean orbit = dim.location().equals(SPACE);
        var run = RUNS.computeIfAbsent(p, ignored -> new Run());
        var d = Survey.record(p, KEY);
        int bits = d.getInt("stamps");
        long tick = elapsed();
        if (!opened && Whiteout.check(p, tick)) return null;
        if (!d.getBoolean("supplied") && tick < LIMIT) {
            d.putBoolean("supplied", true);
            Survey.save(p, KEY, d);
            Winter.issue(p);
            p.sendSystemMessage(text("last.intro"));
        }
        radio(p, run, tick, !earth && d.getBoolean("early"));
        if (!run.loaded) {
            run.loaded = true;
            for (int i=0; i<GOALS.length; ++i)
                if ((bits & (1 << i)) != 0) Survey.award(p, "crossing/" + GOALS[i]);
            if (d.getBoolean("early")) Survey.award(p, "crossing/before_winter");
        }
        if (opened) mark(p,d,0);
        if (earth && !opened && tick < LIMIT) {
            int room = Camp.inspect(p.serverLevel(), p.blockPosition());
            Winter.charge(p, room);
            if ((bits & 2) == 0) {
                run.shelter = room == Camp.READY && Survey.ground(p) ? run.shelter + 1 : 0;
                if (run.shelter >= 15) mark(p,d,1);
            }
        } else if (!earth) {
            run.shelter = 0;
            Winter.leave(p);
        }
        if (earth && tick < LIMIT && (bits & 4) == 0 && steel(p)) {
            mark(p,d,2);
            Winter.give(p,"tfc:seeds/potato",1);
            Winter.give(p,"minecraft:netherite_upgrade_smithing_template",1);
            p.sendSystemMessage(text("last.parcel"));
        }
        if (!opened && tick < LIMIT && (orbit || moon) && (bits & 16) == 0) mark(p,d,4);
        if (!opened && moon && (bits & 32) == 0 && !d.contains("landed") && Survey.ground(p)) {
            if (tick >= LIMIT) {
                d.putLong("landed", tick);
                Survey.save(p, KEY, d);
                p.sendSystemMessage(text("last.late", 1 + tick / DAY));
                return null;
            }
            d.putLong("landed", tick);
            d.putBoolean("early", true);
            mark(p,d,5);
            Survey.award(p,"crossing/before_winter");
            p.setRespawnPosition(p.level().dimension(), p.blockPosition(), p.getYRot(), true, true);
            p.sendSystemMessage(text("last.landed", 1 + tick / DAY));
        }
        if (!opened) return null;
        boolean air = supplied(p);
        int meals = Outfit.inspect(p).portions();
        if (air && meals >= 4) mark(p,d,3);
        if (moon && d.getBoolean("early") && p.isShiftKeyDown() && (d.getInt("stamps") & 32) != 0) {
            int action = MoonPlot.use(p, d, tick);
            if (action != 0) {
                Survey.save(p, KEY, d);
                if (action == 6 || action == 7) mark(p,d,action);
                if (action == 6) p.setRespawnPosition(p.level().dimension(), p.blockPosition(), p.getYRot(), true, true);
            }
        }
        var view = d.copy();
        view.putBoolean("last", true);
        view.putInt("clock", Survey.hour());
        view.putInt("remaining", remaining(tick));
        if (remaining(tick) == 1) view.putString("deadline", countdown(tick));
        view.putInt("loss", Math.round(penalty(tick) * 10));
        view.putInt("temperature", Math.round(Survey.temperature(p) * 10));
        view.putInt("progress", run.shelter);
        view.putInt("portions", meals);
        view.putBoolean("air", air);
        view.putBoolean("moon", moon);
        view.putInt("hours", MoonPlot.hoursLeft(d,tick));
        view.putInt("stage", Integer.bitCount(d.getInt("stamps")));
        return view;
    }
    private Crossing() {}
}
