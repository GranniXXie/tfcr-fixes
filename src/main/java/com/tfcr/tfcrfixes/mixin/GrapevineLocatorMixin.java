package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.VineSearch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.xdpp.kaleidoscopetfctavern.item.GrapevineLocatorItem", remap = false)
abstract class GrapevineLocatorMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true, require = 0)
    private void tfcr$findVine(Level level, Player player, InteractionHand hand,
                              CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (level instanceof ServerLevel server && VineSearch.run(server, player)) {
            cir.setReturnValue(InteractionResultHolder.success(player.getItemInHand(hand)));
        }
    }
}
