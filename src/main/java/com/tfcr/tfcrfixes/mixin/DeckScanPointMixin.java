package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.momosoftworks.coldsweat.api.temperature.block_temp.BlockTemp;
import com.momosoftworks.coldsweat.api.temperature.modifier.BlockTempModifier;
import com.tfcr.tfcrfixes.DeckThermal;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BlockTempModifier.class, remap = false)
public abstract class DeckScanPointMixin {
    @WrapOperation(method = DeckThermal.CALCULATE, at = @At(value = "INVOKE",
            target = "Lcom/momosoftworks/coldsweat/util/world/WorldHelper;getClosestPointOnEntity("
                    + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;)"
                    + "Lnet/minecraft/world/phys/Vec3;"), require = 1, allow = 1)
    private Vec3 tfcr$deckPoint(LivingEntity subject, Vec3 center, Operation<Vec3> original,
            @Local BlockState state, @Local Collection<BlockTemp> sources) {
        if ((Object) this instanceof DeckThermal.Context context) {
            var scan = context.tfcr$activeDeckScan();
            if (scan != null) {
                var point = scan.point(subject, state, sources, center);
                if (point != null) return point;
            }
        }
        return original.call(subject, center);
    }

    @WrapOperation(method = DeckThermal.CALCULATE, at = @At(value = "INVOKE",
            target = DeckThermal.SOURCE_CALL), require = 1, allow = 1)
    private double tfcr$recordSource(BlockTemp source, Level level, LivingEntity subject, BlockState state,
            BlockPos pos, double distance, Operation<Double> original) {
        var scan = (Object) this instanceof DeckThermal.Context context ? context.tfcr$activeDeckScan() : null;
        if (scan == null || !scan.matches(source, level, subject, pos))
            return original.call(source, level, subject, state, pos, distance);
        boolean fan = scan.fan();
        var previous = fan ? scan.enterFan() : null;
        try {
            double raw = original.call(source, level, subject, state, pos, distance);
            scan.note(raw, distance, source);
            return raw;
        } finally {
            if (fan) scan.exitFan(previous);
        }
    }
}
