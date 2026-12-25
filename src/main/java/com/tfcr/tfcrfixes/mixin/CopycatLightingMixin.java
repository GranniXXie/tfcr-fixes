package com.tfcr.tfcrfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Copycats passes the real block position into a material model, including for
 * multi-part blocks. FirmaLife greenhouse models ask for block and sky light.
 * The inherited default uses getLightEngine(), unavailable on Sodium worker
 * snapshots. Ask the underlying snapshot for its cached samples directly.
 */
@Pseudo
@Mixin(targets = {
        "com.copycatsplus.copycats.foundation.copycat.model.FilteredBlockAndTintGetter",
        "com.copycatsplus.copycats.foundation.copycat.model.ScaledBlockAndTintGetter"
}, remap = false)
public abstract class CopycatLightingMixin implements BlockAndTintGetter {
    @Shadow(remap = false) @Final protected BlockAndTintGetter wrapped;

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return wrapped.getBrightness(layer, pos);
    }

    @Override
    public int getRawBrightness(BlockPos pos, int skyDarken) {
        return wrapped.getRawBrightness(pos, skyDarken);
    }
}
