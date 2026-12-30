package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.momosoftworks.coldsweat.api.temperature.block_temp.BlockTemp;
import com.tfcr.tfcrfixes.DeckThermal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.sprocketgames.coldsweataltitude.compat.modifier.SableBlockTempModifier", remap = false)
public abstract class DeckAltitudeSourceMixin {
    @WrapOperation(method = DeckThermal.CALCULATE, at = @At(value = "INVOKE",
            target = DeckThermal.SOURCE_CALL), require = 1, allow = 1)
    private double tfcr$oneSource(BlockTemp source, Level level, LivingEntity actor, BlockState state,
            BlockPos pos, double distance, Operation<Double> original) {
        // Keep shared counters and side effects. Zero is the source API's "no contribution" result.
        double raw = original.call(source, level, actor, state, pos, distance);
        return raw != 0 && DeckThermal.duplicate(source, level, actor, pos) ? 0 : raw;
    }
}
