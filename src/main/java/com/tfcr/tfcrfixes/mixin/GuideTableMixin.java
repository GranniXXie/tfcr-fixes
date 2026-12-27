package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.dries007.tfc.compat.patchouli.component.TableComponent", remap = false)
abstract class GuideTableMixin {
    @Shadow protected int leftBuffer;
    @Shadow protected int firstColumnWidth;
    @Shadow protected int columnWidth;
    @Shadow protected int rowHeight;
    @Shadow protected boolean drawBackground;

    // Only the cell label call. Leave titles, legends and the colour grid at their native size.
    @WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 1, target =
            "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"),
            require = 0)
    private int tfcr$cell(GuiGraphics g, Font font, Component text, int x, int y, int ink,
                          boolean shadow, Operation<Integer> original) {
        if (!drawBackground && rowHeight >= 10) y++;
        // TFC draws every label two pixels from the start of its cell.
        int room = (x == leftBuffer + 2 ? firstColumnWidth : columnWidth) - 2;
        int width = font.width(text);
        if (room < 1 || width <= room) return original.call(g, font, text, x, y, ink, shadow);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale((float) room / width, 1, 1);
            original.call(g, font, text, 0, 0, ink, shadow);
        } finally {
            pose.popPose();
        }
        return x + room;
    }
}
