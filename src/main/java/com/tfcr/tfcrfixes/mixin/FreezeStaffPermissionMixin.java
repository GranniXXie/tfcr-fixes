package com.tfcr.tfcrfixes.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
@Mixin(targets = "dev.freeze_staff.content.FreezeStaffItem", remap = false)
public abstract class FreezeStaffPermissionMixin {
    // Recipe removal cannot revoke pre-existing items. Match /freezestaff,
    // including release and reveal, before raycasting or touching SavedData.
    @Inject(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void tfcr_fixes$requireOperator(Level level, Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!level.isClientSide() && (!(player instanceof ServerPlayer sender)
                || !sender.createCommandSourceStack().hasPermission(2))) {
            player.displayClientMessage(Component.translatable("item.freeze_staff.freeze_staff.admin_only"), true);
            cir.setReturnValue(InteractionResultHolder.fail(player.getItemInHand(hand)));
        }
    }
}
