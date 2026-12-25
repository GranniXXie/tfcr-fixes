package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.LoadedPearlPath;
import com.tfcr.tfcrfixes.TravelSafety;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.util.SpawnInterdictionHandler", remap = false)
public abstract class LoadedPearlMixin {
    @Inject(method = "checkForLeadedBlocks", at = @At("HEAD"), cancellable = true)
    private static void tfcr$loadedPearls(EntityTeleportEvent event, LivingEntity entity,
                                         CallbackInfoReturnable<Boolean> result) {
        if (!(event instanceof EntityTeleportEvent.EnderPearl) || !(entity instanceof ServerPlayer p)) return;
        var path = LoadedPearlPath.check(p.serverLevel(), p.getEyePosition(), event.getTarget());
        if (path == LoadedPearlPath.Result.UNAVAILABLE && p.getServer() != null && p.getServer().isSameThread())
            TravelSafety.notice(p, "pearl");
        result.setReturnValue(path != LoadedPearlPath.Result.CLEAR);
    }
}
