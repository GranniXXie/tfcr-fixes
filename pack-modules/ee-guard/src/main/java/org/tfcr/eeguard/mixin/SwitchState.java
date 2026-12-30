package org.tfcr.eeguard.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.george_vi.electroenergetics.content.cut_off_switch.MomentarySwitchDevice", remap = false)
abstract class SwitchState {
    @Unique private static final ResourceLocation tfcr$momentary = ResourceLocation.parse("electroenergetics:momentary_switch");

    // A tick snapshot or saved record can outlive its block. Use the existing unloaded
    // branch so the pulse still expires without forcing a chunk or writing a replacement.
    @WrapOperation(method = "postTick(Lcom/george_vi/electroenergetics/simulation/SimulationResults;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isLoaded(Lnet/minecraft/core/BlockPos;)Z"),
            require = 1, allow = 1)
    private boolean tfcr$canReadFacing(Level level, BlockPos pos, Operation<Boolean> original) {
        if (!original.call(level, pos)) return false;
        var state = level.getBlockState(pos);
        return state.hasProperty(BlockStateProperties.FACING)
                && tfcr$momentary.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }
}
