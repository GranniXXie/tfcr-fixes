package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.DeckCropClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The provider labels a difference between effective and ambient temperatures as
 * indoor heating. Compare both readings at the same outdoor position on a vessel. */
@Pseudo
@Mixin(targets = "com.yukimods.firmalifehardcore.client.CropTemperatureProvider", remap = false)
public abstract class DeckCropJadeMixin {
    @ModifyArg(method = "appendServerData(Lnet/minecraft/nbt/CompoundTag;Lsnownee/jade/api/BlockAccessor;)V",
            at = @At(value = "INVOKE", target = "Lnet/dries007/tfc/util/climate/ClimateModel;getInstantTemperature("
                    + "Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)F"),
            index = 1, require = 1, allow = 1)
    private BlockPos tfcr$deckAmbient(LevelReader reader, BlockPos pos) {
        return DeckCropClimate.position(reader, pos, DeckCropClimate.Sample.CROP);
    }
}
