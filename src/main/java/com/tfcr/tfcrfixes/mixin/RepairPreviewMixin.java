package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.AnvilRepairs;
import net.dries007.tfc.client.screen.button.AnvilWeldButton;
import net.dries007.tfc.common.blockentities.AnvilBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AnvilWeldButton.class, remap = false)
abstract class RepairPreviewMixin {
    @Shadow @Final private AnvilBlockEntity anvil;
    @Unique private AnvilRepairs.Plan tfcr$lastPreview;
    @Unique private boolean tfcr$missingHammer;

    @Inject(method = "renderWidget", at = @At("HEAD"), require = 1)
    private void tfcr$showRepair(GuiGraphics graphics, int x, int y, float delta, CallbackInfo ci) {
        var button = (Button) (Object) this;
        if (!button.isHoveredOrFocused()) return;
        var plan = AnvilRepairs.inspect(anvil);
        boolean missing = plan != null && plan.problem() == null
                && !AnvilRepairs.hasHammer(anvil, net.minecraft.client.Minecraft.getInstance().player);
        if (missing == tfcr$missingHammer && java.util.Objects.equals(plan, tfcr$lastPreview)) return;
        tfcr$missingHammer = missing;
        tfcr$lastPreview = plan;
        var title = Component.translatable("tfc.tooltip.anvil_weld");
        if (plan != null) title.append("\n").append(missing ? AnvilRepairs.message("hammer") : plan.hint());
        button.setTooltip(Tooltip.create(title));
    }
}
