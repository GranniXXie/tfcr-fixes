package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tfcr.tfcrfixes.PlatedSteel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The one part broken by a player goes through the loot table after disassembly. */
@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.blocks.multiblocks.blockimpl.MultiblockBEHelperCommon", remap = false)
public abstract class SteelPartDropsMixin {
    @Shadow @Final protected BlockEntity be;

    @ModifyReturnValue(method = "getOriginalBlock", at = @At("RETURN"))
    private BlockState tfcr$originalSteel(BlockState state) {
        return PlatedSteel.original(be, state);
    }
}
