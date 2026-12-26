package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.SimpleItemRecipeBlockEntity;
import com.eerussianguy.firmalife.common.blockentities.StringBlockEntity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.dries007.tfc.common.recipes.ItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SimpleItemRecipeBlockEntity.class, remap = false)
abstract class SmokingDisplayMixin {
    @Shadow protected ItemRecipe cachedRecipe;

    // A sync replaces the stack but the client only looks up a recipe when this field is null.
    @Inject(method = "loadAdditional", at = @At("RETURN"), require = 1)
    private void tfcr$refreshRack(CallbackInfo ci) {
        if ((Object) this instanceof StringBlockEntity rack && rack.getLevel() != null && rack.getLevel().isClientSide) {
            cachedRecipe = null;
        }
    }

    // The fire and food are checked every 40 ticks. Leave the server's timer untouched.
    @ModifyReturnValue(method = "getTicksLeft", at = @At("RETURN"), require = 1)
    private long tfcr$waitForSmoke(long ticks) {
        if (ticks < 0 && (Object) this instanceof StringBlockEntity rack && rack.getLevel() != null && rack.getLevel().isClientSide) {
            return 0;
        }
        return ticks;
    }
}
