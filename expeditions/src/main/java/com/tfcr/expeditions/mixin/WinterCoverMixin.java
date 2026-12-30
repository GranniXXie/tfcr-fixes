package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.tfcr.expeditions.FrostedPlants;
import com.tfcr.expeditions.WinterCover;
import com.tfcr.expeditions.WinterTints;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.teamtea.eclipticseasons.client.core.ExtraModelManager", remap = false)
public abstract class WinterCoverMixin {
    // Keep ES's exposure checks, ALWAYS/NONE overrides and ESTFC's final light veto.
    @ModifyExpressionValue(method = "maySnowyAt", require = 2, at = {
        @At(value = "INVOKE", target = "Lcom/teamtea/eclipticseasons/api/misc/client/IMapSlice;isSnowyBlock(Lnet/minecraft/core/BlockPos;)Z"),
        @At(value = "INVOKE", target = "Lcom/teamtea/eclipticseasons/common/core/map/MapChecker;shouldSnowAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;J)Z")
    })
    private static boolean tfcr$snow(boolean original, Level level,
            @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) BlockPos pos) {
        return WinterCover.near(original, level, state, pos);
    }

    // ESTFC makes a new replacement model per call. Never mark Voxy's cached model.
    @ModifyExpressionValue(method = "findModel", at = @At(value = "INVOKE",
        target = "Lcom/teamtea/eclipticseasons/client/core/ExtraModelManager;getSnowyModel(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;II)Lnet/minecraft/client/resources/model/BakedModel;"))
    private static BakedModel tfcr$localModel(BakedModel model) {
        if (model instanceof FrostedPlants.LocalModel local && WinterTints.stage() >= 4)
            local.tfcr$frost();
        return model;
    }
}
