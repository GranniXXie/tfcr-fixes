package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Cosmonautics 26.12.310 checks passenger positions inside a physics substep.
 * A fast ship can move past the last player position before rider ticking. */
@Pseudo
@Mixin(targets = "dev.devce.rocketnautics.content.physics.SpaceTransitionHandler", remap = false)
public abstract class LaunchSeatMixin {
    @Unique private static final ResourceLocation TFCR_SEAT = ResourceLocation.fromNamespaceAndPath("create", "seat");

    // Use the same sample for the rider predicate and the offset on the other side.
    @ModifyExpressionValue(method = {
            "lambda$init$0(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Lnet/minecraft/server/level/ServerPlayer;)Z",
            "lambda$init$2(Ldev/ryanhcode/sable/sublevel/system/SubLevelPhysicsSystem;D)V"
    }, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;position()Lnet/minecraft/world/phys/Vec3;"),
            require = 2, allow = 2)
    private static Vec3 tfcr$seatPosition(Vec3 original, @Local ServerSubLevel ship, @Local ServerPlayer player) {
        var seat = player.getVehicle();
        if (seat == null || seat.isRemoved() || seat.level() != ship.getLevel()
                || !TFCR_SEAT.equals(BuiltInRegistries.ENTITY_TYPE.getKey(seat.getType()))
                || Sable.HELPER.getContaining(ship.getLevel(), seat.position()) != ship
                || ship.boundingBox().toMojang().inflate(10).contains(original)) return original;
        return ship.logicalPose().transformPosition(seat.position());
    }
}
