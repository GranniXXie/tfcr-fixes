package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.tfcrfixes.client.RegionPrefetch;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.xuan.estfc.client.RegionClimateCache", remap = false)
public abstract class RegionPrefetchMixin {
    @Inject(method = "bind(Lnet/minecraft/world/level/Level;)V", at = @At(value = "FIELD",
        target = "Lme/xuan/estfc/client/RegionClimateCache;boundLevel:Ljava/lang/ref/WeakReference;",
        opcode = Opcodes.PUTSTATIC), require = 0)
    private static void tfcr$newBinding(Level level, CallbackInfo ci) {
        RegionPrefetch.reset();
    }

    @ModifyExpressionValue(method = "requestMissing(Lnet/minecraft/world/level/Level;)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;"),
        require = 0)
    private static LocalPlayer tfcr$scanCenter(LocalPlayer player) {
        // The original null-player branch skips just the square scan and still drains requests.
        return player != null && !RegionPrefetch.scan() ? null : player;
    }

    @ModifyExpressionValue(method = "requestMissing(Lnet/minecraft/world/level/Level;)V", at = @At(value = "FIELD",
        target = "Lme/xuan/estfc/client/RegionClimateCache;lastScanTick:J", opcode = Opcodes.GETSTATIC), require = 0)
    private static long tfcr$firstScanTick(long lastScan, Level level) {
        // bind resets the clock but keeps the previous grid. Avoid gameTime - MIN_VALUE overflow.
        return RegionPrefetch.firstScan(lastScan) ? level.getGameTime() - 20L : lastScan;
    }

    @ModifyExpressionValue(method = "tick(Lnet/minecraft/world/level/Level;)V", at = @At(value = "FIELD",
        target = "Lme/xuan/estfc/client/RegionClimateCache;refreshRequested:Z", opcode = Opcodes.GETSTATIC), require = 0)
    private static boolean tfcr$refreshAfterEnable(boolean original) {
        return RegionPrefetch.refresh(original);
    }
}
