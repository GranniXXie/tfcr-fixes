package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.TravelSafety;
import com.tfcr.tfcrfixes.LandingWindow;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.trygve55.eratosthenes.PlayerEventHandler", remap = false)
public abstract class MeridianMessageMixin {
    @Inject(method = "handlePassingTheMeridian", at = @At("HEAD"), cancellable = true, require = 1)
    private static void tfcr$checkGroup(Player player, int half, Vec3 pos, float latitude, CallbackInfo ci) {
        if (player instanceof ServerPlayer p &&
            !LandingWindow.ready(p, pos.x - Math.copySign(2.0 * half, pos.x), pos.z, true)) ci.cancel();
    }

    @Inject(method = "handleWayOutsideTheWorld", at = @At("HEAD"), cancellable = true, require = 1)
    private static void tfcr$checkReturn(Player player, Vec3 pos, int half, CallbackInfo ci) {
        if (player instanceof ServerPlayer p &&
            !LandingWindow.ready(p, Math.copySign(half, pos.x), pos.z, false)) ci.cancel();
    }

    @Inject(method = "sendMessage", at = @At("HEAD"), cancellable = true, require = 0)
    private static void tfcr$explain(Player player, String message, boolean actionBar, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer p)) return;
        String key;
        if (message.startsWith("Crossing the ")) key = message.contains("westwards") ? "west" : "east";
        else if (message.contains("North Pole")) key = "north";
        else if (message.contains("South Pole")) key = "south";
        else if (message.startsWith("You're way outside the world")) key = "outside";
        else return;
        TravelSafety.notice(p, key);
        ci.cancel();
    }
}
