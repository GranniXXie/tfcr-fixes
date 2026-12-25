package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.TravelSafety;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.portal.DimensionTransition;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NetherPortalBlock.class)
public abstract class NetherReturnMixin {
    // A return portal can generate terrain at the scaled destination. Reject invalid targets before the lookup.
    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void tfcr$checkProjection(ServerLevel from, Entity entity, BlockPos pos,
                                       CallbackInfoReturnable<DimensionTransition> result) {
        if (from.dimension() != Level.NETHER || !(entity instanceof ServerPlayer p)
                || !ModList.get().isLoaded("tfc_eratosthenes")) return;
        ServerLevel to = from.getServer().overworld();
        double scale = DimensionType.getTeleportationScale(from.dimensionType(), to.dimensionType());
        if (TravelSafety.outsideMap(to, p.getX() * scale, p.getZ() * scale)) {
            TravelSafety.notice(p, "portal");
            p.setPortalCooldown(80);
            result.setReturnValue(null);
        }
    }

    // An existing linked portal can be offset from the projected coordinates.
    @Inject(method = "getPortalDestination", at = @At("RETURN"), cancellable = true)
    private void tfcr$checkExit(ServerLevel from, Entity entity, BlockPos pos,
                                 CallbackInfoReturnable<DimensionTransition> result) {
        DimensionTransition dest = result.getReturnValue();
        if (dest == null || from.dimension() != Level.NETHER || !(entity instanceof ServerPlayer p)
                || !ModList.get().isLoaded("tfc_eratosthenes")) return;
        if (TravelSafety.outsideMap(dest.newLevel(), dest.pos().x, dest.pos().z)) {
            TravelSafety.notice(p, "portal");
            p.setPortalCooldown(80);
            result.setReturnValue(null);
        }
    }
}
