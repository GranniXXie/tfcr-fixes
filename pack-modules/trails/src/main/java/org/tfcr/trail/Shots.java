
package org.tfcr.trail;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** A reported collision does not imply damage. Discard unconfirmed rays every tick. */
final class Shots {
    private record Shot(UUID target, UUID shooter, Impact.Hit hit) {}
    private static final Map<UUID, Shot> PENDING = new HashMap<>();
    static void clear() { PENDING.clear(); }

    static void impact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow arrow)
            || !(arrow.level() instanceof ServerLevel level) || !Trails.enabled(level)
            || !(arrow.getOwner() instanceof ServerPlayer shooter) || shooter.isSpectator()
            || !(event.getRayTraceResult() instanceof EntityHitResult contact)
            || !(contact.getEntity() instanceof LivingEntity target) || !HuntLoop.huntable(target)) return;
        Vec3 velocity = arrow.getDeltaMovement();
        if (velocity.lengthSqr() < 1E-6) return;
        // Same two-tick chord + penetration allowance as Wounds.locate, restricted to
        // the single mob already selected by the game's collision checks.
        Vec3 start = arrow.position().subtract(velocity);
        Vec3 end = arrow.position().add(velocity).add(velocity.normalize().scale(3));
        Impact.Hit hit = Impact.locate(HuntLoop.species(target),
            new Impact.Ray(start.x, start.y, start.z, end.x, end.y, end.z,
                target.getX(), target.getY(), target.getZ(), target.getBbWidth(), target.getBbHeight(), target.yBodyRot));
        if (hit != null) PENDING.put(arrow.getUUID(), new Shot(target.getUUID(), shooter.getUUID(), hit));
    }

    private static Shot match(LivingEntity target, DamageSource damage) {
        if (!(target.level() instanceof ServerLevel) || !(damage.getDirectEntity() instanceof AbstractArrow arrow)
            || !(damage.getEntity() instanceof ServerPlayer shooter)) return null;
        Shot shot = PENDING.get(arrow.getUUID());
        return shot != null && shot.target.equals(target.getUUID()) && shot.shooter.equals(shooter.getUUID())
            && Trails.enabled(target.level()) && HuntLoop.huntable(target) ? shot : null;
    }

    static void incoming(LivingDamageEvent.Pre event) {
        Shot shot = match(event.getEntity(), event.getSource());
        if (shot == null || !shot.hit.vital() || !Trails.VITAL.get() || !(event.getNewDamage() > 0)) return;
        // No extra attack, bypass damage source or manual death. Protection events
        // and Field Butchery still control whether any death is actually accepted.
        event.setNewDamage(Math.max(event.getNewDamage(), event.getEntity().getHealth()));
    }

    static void after(LivingDamageEvent.Post event) {
        var target = event.getEntity();
        Shot shot = match(target, event.getSource());
        if (shot == null) return;
        PENDING.remove(event.getSource().getDirectEntity().getUUID());
        if (!(event.getNewDamage() > 0)) return;
        boolean lethal = target.getHealth() <= 0;
        Butchery.record(target, shot.shooter, shot.hit.zone(), shot.hit.clean(), lethal, event.getSource());
        HuntLoop.wound(target, shot.hit.zone(), !lethal, event.getSource().getEntity().position());
    }
}
