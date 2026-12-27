package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.expeditions.IceAge;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.blocks.metal.ClocheBlockEntity", remap = false)
public abstract class FrozenClocheMixin {
    @Shadow public boolean renderActive;
    @Shadow protected abstract void sendSyncPacket();

    // IE 12.4.2 checks the seed first. The empty-seed branch skips production
    // and refilling, then exports existing stacks. No inventory is modified here.
    @ModifyExpressionValue(method = "tickServer", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"))
    private boolean tfcr$skipSeed(boolean empty) {
        if (!IceAge.sealed(((BlockEntity) (Object) this).getLevel())) return empty;
        if (renderActive) {
            renderActive = false;
            sendSyncPacket();
        }
        return true;
    }
}
