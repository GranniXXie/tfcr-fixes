package com.tfcr.expeditions;

import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.core.init.ModAttributes;
import com.momosoftworks.coldsweat.core.init.ModEffects;
import java.util.Map;
import java.util.WeakHashMap;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import static com.tfcr.expeditions.Expeditions.text;

/** An individual rescue route. Advancement completion is shared according to normal FTB team rules. */
final class Winter {
    static final String KEY = "tfcr_expeditions.winter_v1";
    static final String[] MILESTONES = {
        "arrival", "kindle", "shelter", "outfit", "supplies", "survey", "beacon", "return"
    };
    static final int WARM_UP = 8, SHELTER = 30, WATCH = 45, DISTANCE = 512, RADIUS = 64;
    static final int CUTOFF = 0;
    private static final ResourceLocation HEAT = Expeditions.id("embers");
    private static final Map<ServerPlayer, Watch> ACTIVE = new WeakHashMap<>();

    private static final class Watch {
        int charging;
        int hold;
        long warned = Long.MIN_VALUE;
        int lastSecond = -1;
    }

    static void give(ServerPlayer p, String item, int count) {
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(item)).ifPresent(value -> {
            ItemStack stack = new ItemStack(value, count);
            if (!p.addItem(stack) && !stack.isEmpty()) p.drop(stack, false);
        });
    }

    private static void welcome(ServerPlayer p, CompoundTag data) {
        data.putBoolean("supplied", true);
        Survey.save(p, KEY, data);
        issue(p);
        p.sendSystemMessage(text("ice.welcome"));
    }

    static void issue(ServerPlayer p) {
        give(p, "tfcr_expeditions:field_log", 1);
        give(p, "tfc:firestarter", 1);
        give(p, "minecraft:stick", 8);
        give(p, "tfc:straw", 2);
        give(p, "tfc:wood/log/pine", 2);
        var grace = p.getEffect(ModEffects.GRACE);
        if (grace == null || grace.endsWithin(17999))
            p.addEffect(new MobEffectInstance(ModEffects.GRACE, 18000, 0, false, false, true));
    }

    static void charge(ServerPlayer p, int room) {
        warm(p, ACTIVE.computeIfAbsent(p, ignored -> new Watch()), room);
    }

    private static void modifier(ServerPlayer p, boolean warm) {
        var freezing = p.getAttribute(ModAttributes.FREEZING_POINT);
        if (freezing == null || (freezing.getModifier(HEAT) != null) == warm) return;
        if (warm) {
            double delta = Temperature.convert(-10, Temperature.Units.C, Temperature.Units.MC, false);
            freezing.addTransientModifier(new AttributeModifier(HEAT, delta, AttributeModifier.Operation.ADD_VALUE));
        } else freezing.removeModifier(HEAT);
    }

    static void leave(ServerPlayer p) {
        ACTIVE.remove(p);
        modifier(p, false);
    }

    // Only server ticks count. Reopening the book cannot charge warmth or shorten a watch.
    private static void warm(ServerPlayer p, Watch w, int room) {
        int remaining = p.getPersistentData().getInt("tfcr_expeditions.heat");
        int was = remaining;
        if ((room & Camp.FIRE) != 0 && !p.isInWater()) {
            w.charging = Math.min(WARM_UP, w.charging + 1);
            if (w.charging == WARM_UP) {
                remaining = Outfit.worn(p) >= 2 ? 360 : 180;
                if (was <= 0) p.displayClientMessage(text("ice.warmed", remaining), true);
            }
        } else {
            w.charging = 0;
            remaining = Math.max(0, remaining - (p.isInWater() ? 6 : p.isInWaterOrRain() ? 2 : 1));
            if (was > 0 && remaining == 0) p.displayClientMessage(text("ice.cool"), true);
        }
        if (remaining != was) p.getPersistentData().putInt("tfcr_expeditions.heat", remaining);
        modifier(p, remaining > 0);
    }

    private static void warn(ServerPlayer p, Watch w, long time) {
        long day = Math.floorDiv(time, 24000L);
        if (w.warned == day) return;
        int wait = IceAge.untilFront(time);
        if (wait == 0 || wait == 1 && Survey.hour() >= 17) {
            w.warned = day;
            p.sendSystemMessage(text(wait == 0 ? "ice.front" : "ice.prep"));
        }
    }

    static CompoundTag observe(ServerPlayer p, boolean opened) {
        if (!Survey.inPlay(p)) {
            leave(p);
            if (opened) p.displayClientMessage(text("survival"), true);
            return null;
        }
        CompoundTag data = Survey.record(p, KEY);
        if (!data.getBoolean("supplied")) welcome(p, data);
        Watch w = ACTIVE.computeIfAbsent(p, ignored -> new Watch());
        int now = p.server.getTickCount();
        boolean step = !opened && now != w.lastSecond;
        BlockPos here = p.blockPosition();
        int room = Camp.inspect(p.serverLevel(), here);
        long date = Calendars.SERVER.getCalendarTicks();
        if (step) {
            w.lastSecond = now;
            warm(p, w, room);
            warn(p, w, date);
        }
        int stage = Math.clamp(data.getInt("stage"), 0, MILESTONES.length);
        if (!opened && (stage == 0 || stage == MILESTONES.length || !Survey.hasLog(p))) {
            w.hold = 0;
            return null;
        }
        boolean shift = opened && p.isShiftKeyDown();
        boolean planted = Survey.ground(p);
        boolean camp = room == Camp.READY && planted;
        BlockPos home = data.contains("home") ? BlockPos.of(data.getLong("home")) : here;
        int distance = Survey.range(here, home);
        int hour = Survey.hour();
        boolean night = hour >= 20 || hour < 5;
        boolean advance = false;
        switch (stage) {
            case 0 -> advance = opened;
            case 1 -> advance = step && w.charging >= WARM_UP;
            case 2 -> {
                if (step) w.hold = camp ? w.hold + 1 : 0;
                advance = w.hold >= SHELTER;
            }
            case 3 -> advance = Outfit.worn(p) >= 2;
            case 4 -> {
                if (shift && camp && Outfit.inspect(p).ready()) {
                    data.putLong("home", here.asLong());
                    data.putLong("start", Calendars.SERVER.getTotalCalendarDays());
                    advance = true;
                }
            }
            case 5 -> {
                if (opened && distance >= DISTANCE && Survey.outdoors(p) && Outfit.inspect(p).ready()) {
                    float temp = Survey.temperature(p);
                    if (temp <= CUTOFF) {
                        data.putInt("reading", Math.round(temp * 10));
                        data.putLong("site", here.asLong());
                        advance = true;
                    }
                }
            }
            case 6 -> {
                BlockPos relay = BlockPos.of(data.getLong("site"));
                if (step) {
                    boolean valid = night && camp && Survey.range(here, relay) <= RADIUS && Outfit.worn(p) >= 2;
                    if (!valid && w.hold > 0) p.displayClientMessage(text("ice.broken"), true);
                    w.hold = valid ? w.hold + 1 : 0;
                }
                advance = w.hold >= WATCH;
            }
            case 7 -> {
                if (shift && distance <= RADIUS && camp && Outfit.inspect(p).portions() > 0) {
                    data.putLong("elapsed", Math.max(0, Calendars.SERVER.getTotalCalendarDays()-data.getLong("start")));
                    advance = true;
                }
            }
        }
        if (advance) {
            w.hold = 0;
            data.putInt("stage", ++stage);
            Survey.save(p, KEY, data);
            Survey.award(p, "winter/" + MILESTONES[stage - 1]);
            p.displayClientMessage(text("stamp", text("ice.title." + (stage-1))), true);
            p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .85f, .77f + stage * .07f);
        }
        if (!opened) return null;
        for (int i = 0; i < stage; ++i) Survey.award(p, "winter/" + MILESTONES[i]);
        var view = data.copy();
        var kit = Outfit.inspect(p);
        view.putBoolean("ice", true);
        view.putInt("temperature", Math.round(Survey.temperature(p) * 10));
        view.putInt("clock", hour);
        view.putInt("front", IceAge.untilFront(date));
        view.putInt("heat", p.getPersistentData().getInt("tfcr_expeditions.heat"));
        view.putInt("charge", w.charging);
        view.putInt("room", room);
        view.putInt("progress", w.hold);
        view.putInt("layers", kit.layers());
        view.putInt("portions", kit.portions());
        view.putBoolean("thermometer", kit.thermometer());
        view.putBoolean("tinder", kit.tinder());
        view.putBoolean("ground", planted);
        view.putBoolean("sky", Survey.outdoors(p));
        view.putBoolean("night", night);
        view.putInt("return", distance);
        if (data.contains("site")) view.putInt("relay", Survey.range(here, BlockPos.of(data.getLong("site"))));
        return view;
    }

    private Winter() {}
}
