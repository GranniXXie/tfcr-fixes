package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.expeditions.WinterRoxySample;
import com.tfcr.expeditions.WinterTints;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.rasanovum.roxyhost.tfc.RoxyTfcAdapter", remap = false)
public abstract class WinterRoxyFallbackMixin {
    @Unique private static final String TFCR_COLOR = "Lnet/minecraft/client/color/block/BlockColors;getColor("
        + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;"
        + "Lnet/minecraft/core/BlockPos;I)I";

    // These two reads are Roxy's default palette. The two position-aware
    // reads are left alone. Both routes reach the same TFC colour providers.
    @WrapOperation(method = "evaluate(Ljava/lang/Object;IIILjava/lang/Object;Ljava/lang/Object;)[Ljava/lang/Object;",
        require = 0, at = {
            @At(value = "INVOKE", target = TFCR_COLOR, ordinal = 0),
            @At(value = "INVOKE", target = TFCR_COLOR, ordinal = 1)
        })
    private static int tfcr$sampleFallback(BlockColors colors, BlockState state, BlockAndTintGetter world,
                                          BlockPos pos, int index, Operation<Integer> original) {
        if (pos != null || world != null || WinterTints.stage() == 0)
            return original.call(colors, state, world, pos, index);
        return WinterRoxySample.sample(() -> original.call(colors, state, null, null, index));
    }
}
