/*
 * Wildlands 1.0.1+mc1.21.11 (16zk, MIT) inspired the persistent gut wound.
 * This experiment uses TFC: Field Butchery's configured roll bounds.
 */
package org.tfcr.trail;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Server-thread bridge between confirmed hunting hits and the existing carcass. */
public final class Butchery {
    private Butchery() {}

    private static final String KEY = "tfcr_trail_hunt";

    // Only a synchronous conversion by Field Butchery may stamp the carcass.
    // A prevented death must not leave a reusable claim in a save or retain a level.
    private record Pending(WeakReference<DamageSource> source, long tick, String quality) {}
    private static final Map<LivingEntity, Pending> PENDING = new WeakHashMap<>();

    private static boolean eligible(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !Trails.enabled(level)) return false;
        return switch (BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString()) {
            case "tfc:deer", "tfc:caribou", "tfc:moose", "tfc:boar",
                 "tfc:gazelle", "tfc:bongo", "tfc:wildebeest", "tfc:bison" -> true;
            default -> false;
        };
    }

    /** Call once per accepted, positive-damage hunting hit from LivingDamageEvent.Post. */
    public static void record(LivingEntity target, UUID shooter, String zone, boolean clean,
                              boolean lethal, DamageSource source) {
        if (!eligible(target) || !(source.getDirectEntity() instanceof Projectile)
                || !(source.getEntity() instanceof Player player) || !player.getUUID().equals(shooter)) return;
        CompoundTag data = target.getPersistentData();
        if (data.contains("lac_stage")) return;

        CompoundTag hunt = data.getCompound(KEY);
        boolean first = hunt.getInt("hits") == 0;
        boolean gut = hunt.getBoolean("gut") || "gut".equals(zone);
        // Only the distinction between one and multiple hits is needed.
        hunt.putInt("hits", first ? 1 : 2);
        hunt.putBoolean("gut", gut);
        data.put(KEY, hunt);

        PENDING.remove(target);
        if (lethal && target.getHealth() <= 0) {
            String quality = gut ? "gut" : first && clean ? "clean" : "normal";
            PENDING.put(target, new Pending(new WeakReference<>(source), target.level().getGameTime(), quality));
        }
    }

    /** Invoked immediately after the original handler cancels death for a new carcass. */
    public static void converted(LivingDeathEvent event) {
        LivingEntity target = event.getEntity();
        Pending hit = PENDING.remove(target);
        if (hit == null || hit.source().get() != event.getSource()
                || hit.tick() != target.level().getGameTime() || !event.isCanceled() || !eligible(target)) return;
        CompoundTag data = target.getPersistentData();
        if (!data.contains(KEY) || !data.contains("lac_stage") || data.getInt("lac_stage") != 0) return;
        data.getCompound(KEY).putString("quality", hit.quality());
    }

    /** Read-only view. Empty means no matching conversion or the experiment is disabled. */
    public static String quality(Entity entity) {
        if (!eligible(entity)) return "";
        CompoundTag data = entity.getPersistentData();
        return data.contains("lac_stage") ? data.getCompound(KEY).getString("quality") : "";
    }

    public static int meat(Entity entity, int original, int min, int max) {
        return switch (quality(entity)) {
            case "clean" -> max;
            case "gut" -> min;
            default -> original;
        };
    }
}
