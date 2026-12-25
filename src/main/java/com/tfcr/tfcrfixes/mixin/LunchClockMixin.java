package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.LunchClock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class LunchClockMixin {
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"), require = 1)
    private void tfcr$markMeals(CompoundTag tag, CallbackInfo ci) {
        if (net.neoforged.fml.ModList.get().isLoaded("tfc")) LunchClock.save((ServerPlayer) (Object) this, tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"), require = 1)
    private void tfcr$resumeMeals(CompoundTag tag, CallbackInfo ci) {
        if (net.neoforged.fml.ModList.get().isLoaded("tfc")) LunchClock.load((ServerPlayer) (Object) this, tag);
    }
}
