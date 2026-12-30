package com.tfcr.expeditions;

import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.core.init.ModAttributes;
import com.momosoftworks.coldsweat.core.init.ModEffects;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import static com.tfcr.expeditions.Expeditions.text;

/** Shared warmth and first supplies for the current story. */
final class Winter {
    private static final int WARM_UP = 8;
    private static final ResourceLocation HEAT = Expeditions.id("embers");
    private static final Map<ServerPlayer, Watch> ACTIVE = new WeakHashMap<>();

    private static final class Watch {
        int charging;
    }

    static void give(ServerPlayer p, String item, int count) {
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(item)).ifPresent(value -> {
            ItemStack stack = new ItemStack(value, count);
            if (!p.addItem(stack) && !stack.isEmpty()) p.drop(stack, false);
        });
    }

    static void issue(ServerPlayer p) {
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
}
