package com.tfcr.tfcrfixes.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opportunistic lake restocking must not turn a teleport into a synchronous chunk load. */
@Pseudo
@Mixin(targets = "dev.travelboy.handson_tfc_fishing.life.LakeFish", remap = false)
public abstract class LakeFishMixin {
    @Inject(method = "look(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true)
    private static void tfcr$loadedWaters(ServerLevel level, ServerPlayer player, CallbackInfo callback) {
        // 1.3.2 picks a point 12–24 blocks away, scans a 5x5 surface and
        // raycasts back to the player. Skip only this periodic attempt.
        var source = level.getChunkSource();
        int x = player.getBlockX(), z = player.getBlockZ();
        for (int cx = (x - 26) >> 4; cx <= (x + 26) >> 4; cx++) {
            for (int cz = (z - 26) >> 4; cz <= (z + 26) >> 4; cz++) {
                if (source.getChunkNow(cx, cz) == null) {
                    callback.cancel();
                    return;
                }
            }
        }
    }
}
