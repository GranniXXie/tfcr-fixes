package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.client.SectionBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "me.cortex.voxy.common.world.WorldSection", remap = false)
public abstract class VoxySpareArraysMixin {
    @ModifyConstant(method = "_releaseArray", constant = @Constant(intValue = 400), require = 0)
    private int tfcr$arrayReuse(int original) {
        return SectionBudget.arrays(original);
    }
}
