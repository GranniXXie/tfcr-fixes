package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * In Sable 2.0.7 simply loading terrain puts static colliders in the Rapier
 * world. Solving them while there has never been a dynamic object can cost
 * most of a tick. Keep pre/post, terrain writes, queries and the native clock.
 * This latch belongs to one pipeline and can only turn simulation on.
 */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline", remap = false)
public abstract class EmptyPhysicsMixin {
    @Shadow @Final private ServerLevel level;
    @Unique private boolean tfcr$checked;
    @Unique private boolean tfcr$emptyStart;
    @Unique private volatile boolean tfcr$entered;

    // The pipeline is allocated inside the Level constructor, before
    // ServerLevel assigns its server. Defer the check until the first tick.
    @Unique
    private void tfcr$checkPipeline() {
        var server = level.getServer();
        if (server == null) return;
        tfcr$checked = true;
        tfcr$emptyStart = server.isSingleplayer()
                && !Boolean.getBoolean("tfcr.forceSableStep")
                && ModList.get().getModContainerById("sable")
                    .map(mod -> "2.0.7".equals(mod.getModInfo().getVersion().toString())).orElse(false);
    }

    @Inject(method = {
            "add(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/companion/math/Pose3dc;)V",
            "add(Ldev/ryanhcode/sable/api/sublevel/KinematicContraption;)V"
        }, at = @At("HEAD"), require = 2)
    private void tfcr$beforeBody(CallbackInfo ci) {
        tfcr$entered = true;
    }

    @Inject(method = {"addBox", "addRope", "addConstraint"}, at = @At("HEAD"), require = 3)
    private void tfcr$beforeAttachment(CallbackInfoReturnable<?> ci) {
        tfcr$entered = true;
    }

    @WrapOperation(method = "physicsTick(D)V", at = @At(value = "INVOKE", target =
            "Ldev/ryanhcode/sable/physics/impl/rapier/Rapier3D;step(JD)V"))
    private void tfcr$stepIfNeeded(long handle, double delta, Operation<Void> step) {
        if (!tfcr$checked) tfcr$checkPipeline();
        if (!tfcr$emptyStart || tfcr$entered) step.call(handle, delta);
    }
}
