package com.tfcr.expeditions.mixin;

import com.tfcr.expeditions.IceAge;
import net.dries007.tfc.common.blocks.crop.WildCropBlock;
import net.dries007.tfc.common.blocks.crop.WildDoubleCropBlock;
import net.dries007.tfc.common.blocks.plant.GrowingBranchingCactusBlock;
import net.dries007.tfc.common.blocks.plant.fruit.FruitTreeLeavesBlock;
import net.dries007.tfc.common.blocks.plant.fruit.FruitTreeSaplingBlock;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Only intercept growth on these blocks. Leave support checks and decay alone.
@Mixin(value = {WildCropBlock.class, WildDoubleCropBlock.class, GrowingBranchingCactusBlock.class,
        FruitTreeLeavesBlock.class, FruitTreeSaplingBlock.class, BambooSaplingBlock.class,
        MushroomBlock.class}, remap = false)
public abstract class FrozenSproutMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void tfcr$stopSprouts(BlockState state, ServerLevel level, BlockPos pos,
            RandomSource random, CallbackInfo ci) {
        if (IceAge.sealed(level)) ci.cancel();
    }
}
