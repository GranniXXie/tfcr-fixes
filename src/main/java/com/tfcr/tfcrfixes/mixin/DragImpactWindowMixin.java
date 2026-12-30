package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.tfcrfixes.DragImpactWindow;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem", remap = false)
public abstract class DragImpactWindowMixin implements DragImpactWindow {
    @Unique private final List<DragImpactWindow.Grip> tfcr$grips = new ArrayList<>();
    @Unique private boolean tfcr$solvingDrag;

    // Sable 2.0.7 posts this event once per substep. Simulated runs its sessions inside the event.
    @Inject(method = "tickPipelinePhysics", at = @At(value = "INVOKE", target =
            "Ldev/ryanhcode/sable/platform/SableEventPublishPlatform;prePhysicsTick(Ldev/ryanhcode/sable/sublevel/system/SubLevelPhysicsSystem;D)V"), require = 1)
    private void tfcr$beginSubstep(CallbackInfo ci) {
        tfcr$grips.clear();
    }

    @Override public void tfcr$addGrip(DragImpactWindow.Grip grip) {
        tfcr$grips.add(grip);
    }

    @Override public boolean tfcr$solvingDrag() {
        return tfcr$solvingDrag;
    }

    @Override public boolean tfcr$hasGrip(ServerSubLevel ship) {
        for (int i = 0; i < tfcr$grips.size(); i++) {
            if (tfcr$grips.get(i).tfcr$holds(ship)) return true;
        }
        return false;
    }

    @WrapOperation(method = "tickPipelinePhysics", at = @At(value = "INVOKE", target =
            "Ldev/ryanhcode/sable/api/physics/PhysicsPipeline;physicsTick(D)V"), require = 1)
    private void tfcr$solve(PhysicsPipeline pipeline, double dt, Operation<Void> original) {
        tfcr$solvingDrag = !tfcr$grips.isEmpty();
        try {
            original.call(pipeline, dt);
        } finally {
            tfcr$solvingDrag = false;
            tfcr$grips.clear();
        }
    }
}
