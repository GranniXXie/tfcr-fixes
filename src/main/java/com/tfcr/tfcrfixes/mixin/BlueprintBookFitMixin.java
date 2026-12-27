package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional layout patch for TFC Blacksmith's Blueprint 0.1.0, Minecraft 1.21.1.
 * Only this book screen is targeted. Nothing in a method signature references the optional jar.
 */
@Pseudo
@Mixin(targets = "com.z1z1y2.tfcblacksmithsblueprint.client.BlueprintViewScreen", remap = false)
abstract class BlueprintBookFitMixin {
    @Unique private static final int[] tfcr$srcY = {0, 32, 148, 182}, tfcr$dstY = {0, 32, 157, 191};
    @Unique private static final int[] tfcr$srcX = {20, 46, 138, 166}, tfcr$dstX = {2, 28, 163, 191};
    @Unique private static final String tfcr$bfRender = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V";
    @Unique private boolean tfcr$bfSupported;
    @Unique private boolean tfcr$bfPaper;
    @Unique private int tfcr$bfX, tfcr$bfY, tfcr$bfMouseX, tfcr$bfMouseY;
    @Unique private Font tfcr$bfFont;
    @Unique private Component tfcr$bfHint;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void tfcr$bfVersion(CallbackInfo ci) {
        var addon = ModList.get().getModContainerById("tfcblacksmithsblueprint");
        tfcr$bfSupported = !Boolean.getBoolean("tfcr.stockBlueprintBook") && addon.isPresent()
                && "0.1.0".equals(addon.get().getModInfo().getVersion().toString());
    }

    @Inject(method = tfcr$bfRender, at = @At("HEAD"), require = 0)
    private void tfcr$bfBegin(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
        tfcr$bfPaper = false;
        tfcr$bfFont = null;
        tfcr$bfHint = null;
        tfcr$bfMouseX = mx;
        tfcr$bfMouseY = my;
    }

    // The nominal 192x192 book has artwork only at x=20..165, y=1..180. Keep corners at native
    // resolution. The expanded paper covers x=16..175, y=14..171 without moving any hit boxes.
    @WrapOperation(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V"),
            require = 0)
    private void tfcr$bfBook(GuiGraphics g, ResourceLocation texture, int x, int y, float u, float v,
                             int w, int h, int tw, int th, Operation<Void> original) {
        if (!tfcr$bfSupported || u != 0 || v != 0 || w != 192 || h != 192 || tw != 256 || th != 256
                || !"tfcblacksmithsblueprint".equals(texture.getNamespace())
                || !"textures/gui/blueprint_book.png".equals(texture.getPath())) {
            original.call(g, texture, x, y, u, v, w, h, tw, th);
            return;
        }
        var pose = g.pose();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int sw = tfcr$srcX[col + 1] - tfcr$srcX[col], sh = tfcr$srcY[row + 1] - tfcr$srcY[row];
                pose.pushPose();
                try {
                    pose.translate(x + tfcr$dstX[col], y + tfcr$dstY[row], 0);
                    pose.scale((tfcr$dstX[col + 1] - tfcr$dstX[col]) / (float) sw,
                            (tfcr$dstY[row + 1] - tfcr$dstY[row]) / (float) sh, 1);
                    original.call(g, texture, 0, 0, (float) tfcr$srcX[col], (float) tfcr$srcY[row], sw, sh, tw, th);
                } finally {
                    pose.popPose();
                }
            }
        }
        tfcr$bfX = x;
        tfcr$bfY = y;
        tfcr$bfPaper = true;
    }

    // A single local feeds the scissor's left edge, all eight icons and both text lines.
    // The original item-name wrap ends at x=87. The scrollbar stays at x=177.
    @ModifyConstant(method = tfcr$bfRender, constant = @Constant(intValue = 98, ordinal = 0), require = 0)
    private int tfcr$bfColumn(int x) {
        return tfcr$bfPaper ? 90 : x;
    }

    @WrapOperation(method = tfcr$bfRender, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"),
            require = 0)
    private int tfcr$bfText(GuiGraphics g, Font font, Component text, int x, int y, int ink,
                            boolean shadow, Operation<Integer> original) {
        if (tfcr$bfPaper) {
            tfcr$bfFont = font;
            int line = y - tfcr$bfY;
            if (line == 18) {
                int oldCenter = x - tfcr$bfX + font.width(text) / 2;
                if (oldCenter == 59) return tfcr$bfFit(g, text, 16, 102, 14, ink, true, shadow);
                if (oldCenter == 122) return tfcr$bfFit(g, text, 105, 175, 14, ink, true, shadow);
            }
            if (x == tfcr$bfX + 31 && line == 174)
                return tfcr$bfFit(g, text, 16, 87, 155, ink, false, shadow);
            if (x == tfcr$bfX + 31 && (line == 116 || line == 132) && font.width(text) > 56)
                return tfcr$bfFit(g, text, 16, 87, line, ink, false, shadow);
        }
        return original.call(g, font, text, x, y, ink, shadow);
    }

    // Both the localized operation (including its number) and the bracketed code arrive as
    // complete Components. Preserve the native line height and all text, even on row ten.
    @Inject(method = "drawFittedString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/network/chat/Component;IIII)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void tfcr$bfRow(GuiGraphics g, Component text, int x, int y, int end, int ink, CallbackInfo ci) {
        if (!tfcr$bfPaper || tfcr$bfFont == null || end != tfcr$bfX + 176) return;
        int first = x - tfcr$bfX, line = y - tfcr$bfY;
        if ((first != 107 && first != 115) || line < 28 || line > 163 || (line - 28) % 9 != 0) return;
        tfcr$bfFit(g, text, first, 176, line, ink, false, false);
        ci.cancel();
    }

    @Unique
    private int tfcr$bfFit(GuiGraphics g, Component text, int from, int to, int line,
                           int ink, boolean centered, boolean shadow) {
        int width = tfcr$bfFont.width(text);
        int room = to - from;
        int drawn = Math.min(width, room);
        int x = tfcr$bfX + from + (centered ? (room - drawn) / 2 : 0);
        int y = tfcr$bfY + line;
        if (width <= room) return g.drawString(tfcr$bfFont, text, x, y, ink, shadow);
        if (tfcr$bfMouseX >= x && tfcr$bfMouseX < x + drawn && tfcr$bfMouseY >= y
                && tfcr$bfMouseY < y + tfcr$bfFont.lineHeight) tfcr$bfHint = text;
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale(room / (float) width, 1, 1);
            g.drawString(tfcr$bfFont, text, 0, 0, ink, shadow);
        } finally {
            pose.popPose();
        }
        return x + drawn;
    }

    // The original row scissor has been released here. Only a compressed string gets a tooltip.
    @Inject(method = tfcr$bfRender, at = @At("RETURN"), require = 0)
    private void tfcr$bfEnd(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
        if (tfcr$bfPaper && tfcr$bfHint != null && tfcr$bfFont != null)
            g.renderTooltip(tfcr$bfFont, tfcr$bfHint, mx, my);
        tfcr$bfPaper = false;
        tfcr$bfHint = null;
        tfcr$bfFont = null;
    }
}
