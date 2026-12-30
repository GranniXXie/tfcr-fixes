package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.DragImpactWindow;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback.CollisionResult;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.physics.callback.FragileBlockCallback", remap = false)
public abstract class StaffFragileImpactMixin {
    // Native fragile blocks break immediately in onHit. Keep all preceding checks intact.
    @Inject(method = "sable$onCollision(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lorg/joml/Vector3d;D)Ldev/ryanhcode/sable/api/physics/callback/BlockSubLevelCollisionCallback$CollisionResult;",
            at = @At(value = "INVOKE", target =
                "Ldev/ryanhcode/sable/physics/callback/FragileBlockCallback;onHit(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lorg/joml/Vector3d;)Ldev/ryanhcode/sable/api/physics/callback/BlockSubLevelCollisionCallback$CollisionResult;"),
            cancellable = true, require = 1, allow = 1)
    private void tfcr$keepContact(BlockPos pos, BlockPos other, Vector3d point, double impact,
                                  CallbackInfoReturnable<CollisionResult> cir) {
        if (DragImpactWindow.protects(pos, other)) cir.setReturnValue(CollisionResult.NONE);
    }
}
