package com.tfcr.tfcrfixes.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.client.book.gui.GuiBookEntry;

@Pseudo
@Mixin(targets = "vazkii.patchouli.client.book.gui.GuiBook", remap = false)
abstract class GuideHeadingMixin {
    @Unique private static final ResourceLocation tfcr$guideId = ResourceLocation.parse("tfc:field_guide");

    // Patchouli gets the second recipe's heading directly from the output stack.
    // Fit both overloads while keeping the stack's full translated name elsewhere.
    @Inject(method = "drawCenteredStringNoShadow(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/util/FormattedCharSequence;III)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void tfcr$recipe(GuiGraphics g, FormattedCharSequence text, int x, int y, int color, CallbackInfo ci) {
        tfcr$fitHeading(g, text, x, y, color, ci);
    }

    @Inject(method = "drawCenteredStringNoShadow(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/String;III)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void tfcr$title(GuiGraphics g, String text, int x, int y, int color, CallbackInfo ci) {
        if (x == GuiBook.PAGE_WIDTH / 2 && text != null) {
            tfcr$fitHeading(g, Component.literal(text).getVisualOrderText(), x, y, color, ci);
        }
    }

    @Unique
    private void tfcr$fitHeading(GuiGraphics g, FormattedCharSequence text, int x, int y, int color, CallbackInfo ci) {
        if (x != GuiBook.PAGE_WIDTH / 2 || !((Object) this instanceof GuiBookEntry entry)
                || !tfcr$guideId.equals(entry.book.id) || text == null) return;
        Font font = Minecraft.getInstance().font;
        int width = font.width(text);
        if (width <= GuiBook.PAGE_WIDTH) return;
        float scale = (float) (GuiBook.PAGE_WIDTH - 2) / width;
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y + 4, 0);
            pose.scale(scale, scale, 1);
            g.drawString(font, text, -width / 2, -4, color, false);
        } finally {
            pose.popPose();
        }
        ci.cancel();
    }
}
