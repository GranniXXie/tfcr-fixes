package com.tfcr.tfcrfixes.mixin;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Cosmonautics 26.12.310 builds a literal English Shift hint before
 * consulting its translated technical summary. Localise just that row. */
@Pseudo
@Mixin(targets = "dev.devce.rocketnautics.client.ClientTooltipHelper", remap = false)
public abstract class SpaceHintMixin {
    @ModifyArg(method = "appendTooltip", at = @At(value = "INVOKE",
            target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0), index = 0, require = 0)
    private static Object tfcr$translateHint(Object row) {
        if (!(row instanceof Component line) || !line.getString().equals("Hold [Shift] for Summary")) return row;
        return Component.translatable("tooltip.tfcr.space_summary",
                Component.literal("Shift").withStyle(Screen.hasShiftDown() ? ChatFormatting.WHITE : ChatFormatting.GRAY))
                .withStyle(ChatFormatting.DARK_GRAY);
    }
}
