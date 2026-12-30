package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.tfcrfixes.DragImpactWindow;
import dev.ryanhcode.sable.api.physics.callback.BlockSubLevelCollisionCallback.CollisionResult;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.plot.EmbeddedPlotLevelAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.sable.collision_damage.SablePreSolverDamage$UniversalFragileCallback", remap = false)
public abstract class StaffImpactMixin {
    @Unique private static final TagKey<Block> tfcr$hull = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("tfcr_fixes", "impact_resistant"));

    // SCD 1.0.8 resolves a ship cell through either its plot or its absolute storage position.
    // Use SCD's own negative-hardness path to keep the solver contact without breaking the hull.
    @WrapOperation(method = "sable$onCollision", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/state/BlockState;getDestroySpeed(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F"),
            require = 2, allow = 2)
    private float tfcr$impactStrength(BlockState state, BlockGetter view, BlockPos pos, Operation<Float> original) {
        if (state.is(tfcr$hull)) {
            if (view instanceof EmbeddedPlotLevelAccessor) return -1F;
            if (view instanceof ServerLevel level) {
                var plots = SubLevelContainer.getContainer(level);
                if (plots != null && plots.inBounds(pos)) return -1F;
            }
        }
        return original.call(state, view, pos);
    }

    // Do not enqueue a break or request removal of the solver contact.
    @Inject(method = "sable$onCollision(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lorg/joml/Vector3d;D)Ldev/ryanhcode/sable/api/physics/callback/BlockSubLevelCollisionCallback$CollisionResult;",
            at = @At(value = "INVOKE", target =
                "Lcom/sable/collision_damage/SablePreSolverDamage;queueBlockBreak(Ldev/ryanhcode/sable/sublevel/system/SubLevelPhysicsSystem;Lcom/sable/collision_damage/SablePreSolverDamage$CollisionTarget;Lorg/joml/Vector3d;D)V"),
            cancellable = true, require = 1, allow = 1)
    private void tfcr$keepContact(BlockPos pos, BlockPos other, Vector3d point, double impact,
                                  CallbackInfoReturnable<CollisionResult> cir) {
        if (DragImpactWindow.protects(pos, other)) cir.setReturnValue(CollisionResult.NONE);
    }
}
