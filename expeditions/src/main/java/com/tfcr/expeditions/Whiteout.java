package com.tfcr.expeditions;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import static com.tfcr.expeditions.WinterClock.*;
import static com.tfcr.expeditions.Expeditions.text;

final class Whiteout {
    // Normal player data survives reconnects. A new life gets a fresh (short) exposure window.
    private static final String EXPOSURE = "tfcr_expeditions.whiteout";

    private static boolean lost(ServerPlayer p) {
        return p.level().dimension() == Level.OVERWORLD || !Crossing.escaped(p);
    }

    static void food(LivingEntityUseItemEvent.Start e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !IceAge.exodus(p.server) || elapsed() < LIMIT ||
                p.isCreative() || p.isSpectator() || !lost(p)) return;
        var stack = e.getItem();
        if (FoodCapability.get(stack) != null || stack.getFoodProperties(p) != null) {
            e.setCanceled(true);
            p.displayClientMessage(text("last.frozen"), true);
        }
    }

    static boolean check(ServerPlayer p, long now) {
        if (now < 324 * DAY) return false;
        boolean earth = p.level().dimension() == Level.OVERWORLD;
        boolean outside = earth && p.serverLevel().canSeeSky(p.blockPosition().above());
        if (now < LIMIT && !outside) return false;
        if (now >= LIMIT && !lost(p)) {
            p.getPersistentData().remove(EXPOSURE);
            return false;
        }
        float max = p.getMaxHealth();
        float cost = outside && now >= LIMIT ? .10f : .02f;
        float target = p.getHealth() - max * cost;
        if (now >= LIMIT) {
            int spent = p.getPersistentData().getInt(EXPOSURE);
            if (spent == 0) p.sendSystemMessage(text("last.final"));
            spent += outside ? 5 : 1;
            p.getPersistentData().putInt(EXPOSURE, spent);
            target = Math.min(target, max * (50 - spent) / 50f);
            p.getFoodData().setFoodLevel(0);
            p.getFoodData().setSaturation(0);
            if (spent >= 50) {
                p.kill();
                return true;
            }
        }
        p.setTicksFrozen(Math.max(p.getTicksFrozen(), 100));
        p.hurt(p.damageSources().freeze(), max * cost);
        // Even insulation and Resistance cannot cancel the final environmental loss.
        if (p.isAlive() && p.getHealth() > target) {
            if (target <= 0) p.kill();
            else p.setHealth(target);
        }
        return !p.isAlive();
    }
    private Whiteout() {}
}
