package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.DryingMatBlockEntity;
import com.eerussianguy.firmalife.common.blocks.SolarDrierBlock;
import com.eerussianguy.firmalife.compat.tooltip.FLTooltips;
import com.tfcr.tfcrfixes.SolarDrying;
import java.util.function.Consumer;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FLTooltips.BlockEntities.class, remap = false)
abstract class SolarTooltipMixin {
    // The solar drier is registered with DRYING_MAT but fails its DryingMatBlock test.
    @Inject(method = "lambda$static$5", at = @At("HEAD"), cancellable = true, require = 0, allow = 1)
    private static void tfcr$solarTime(Level level, BlockState state, BlockPos pos, BlockEntity block,
                                        Consumer<Component> output, CallbackInfo ci) {
        if (!(state.getBlock() instanceof SolarDrierBlock) || !(block instanceof DryingMatBlockEntity mat)) return;
        ci.cancel();
        if (mat.viewStack().isEmpty() || mat.getCachedRecipe() == null) return;
        long left = mat.getTicksLeft();
        if (left <= 0) return;
        if (block instanceof SolarDrying drier && drier.tfcr$pausedForRain()) {
            output.accept(Component.translatable("tfcr_fixes.solar.rain").withStyle(ChatFormatting.AQUA));
        }
        output.accept(Component.translatable("tfc.jade.time_left", Calendars.get(level).getTimeDelta(left)));
    }
}
