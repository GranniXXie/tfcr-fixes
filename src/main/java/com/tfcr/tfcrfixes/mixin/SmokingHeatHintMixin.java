package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.StringBlockEntity;
import com.eerussianguy.firmalife.common.blocks.StringBlock;
import com.eerussianguy.firmalife.compat.tooltip.FLTooltips;
import com.eerussianguy.firmalife.config.FLConfig;
import java.util.function.Consumer;
import net.dries007.tfc.common.blocks.devices.FirepitBlock;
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
abstract class SmokingHeatHintMixin {
    // Firmalife 3.0.16's STRING tooltip also counts down over a cold or absent fire.
    // Match that particular callback and its firepit lookup. Never intercept the other workstations.
    @Inject(method = "lambda$static$6", at = @At(value = "INVOKE", target =
            "Lcom/eerussianguy/firmalife/common/blocks/StringBlock;findFirepit(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Lnet/dries007/tfc/common/blockentities/FirepitBlockEntity;"),
            cancellable = true, require = 0, allow = 1)
    private static void tfcr$waitForFire(Level level, BlockState state, BlockPos pos, BlockEntity entity,
                                          Consumer<Component> output, CallbackInfo ci) {
        if (!level.isClientSide || !(entity instanceof StringBlockEntity rack)
                || rack.viewStack().isEmpty() || rack.getCachedRecipe() == null) return;
        var fire = StringBlock.findFirepit(level, pos);
        if (fire != null && (fire.getBlockState().getValue(FirepitBlock.LIT) || fire.getTemperature() > 0)) return;
        var message = fire == null
                ? Component.translatable("tfcr_fixes.smoke.missing", FLConfig.SERVER.smokingFirepitRange.get())
                : Component.translatable("tfcr_fixes.smoke.cold");
        output.accept(message.withStyle(ChatFormatting.GOLD));
        ci.cancel();
    }
}
