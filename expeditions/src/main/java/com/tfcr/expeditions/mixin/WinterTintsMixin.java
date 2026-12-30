package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tfcr.expeditions.WinterTints;
import net.dries007.tfc.client.TFCColors;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Both TFC and AFC register these providers. Sodium also calls them directly.
// Keep null-position inventory colors, untinted faces and snowy overlays intact.
@Mixin(value = TFCColors.class, remap = false)
public abstract class WinterTintsMixin {
    @ModifyReturnValue(method = "getGrassColor", at = @At("RETURN"))
    private static int tfcr$grass(int color, BlockPos pos, int index) {
        return WinterTints.tintAt(color, WinterTints.GRASS, pos);
    }

    @ModifyReturnValue(method = "getTallGrassColor", at = @At("RETURN"))
    private static int tfcr$herb(int color, BlockPos pos, int index) {
        return WinterTints.tintAt(color, WinterTints.HERB, pos);
    }

    @ModifyReturnValue(method = "getSeasonalFoliageColor(Lnet/minecraft/core/BlockPos;II)I", at = @At("RETURN"))
    private static int tfcr$broadleaf(int color, BlockPos pos, int index, int autumn) {
        return WinterTints.tintAt(color, WinterTints.BROADLEAF, pos);
    }

    @ModifyReturnValue(method = "getFoliageColor", at = @At("RETURN"))
    private static int tfcr$needle(int color, BlockPos pos, int index) {
        return WinterTints.tintAt(color, WinterTints.NEEDLE, pos);
    }
}
