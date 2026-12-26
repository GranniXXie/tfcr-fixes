package com.tfcr.tfcrfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Call the native movement callback without taking a compile-time dependency on Create. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.base.KineticBlock", remap = false)
public interface KineticShapeAccess {
    @Invoker("updateIndirectNeighbourShapes")
    void tfcr$resetMovedKinetics(BlockState state, LevelAccessor level, BlockPos pos, int flags, int depth);
}
