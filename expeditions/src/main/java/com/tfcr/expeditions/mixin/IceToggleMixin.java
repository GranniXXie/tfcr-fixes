package com.tfcr.expeditions.mixin;

import com.tfcr.expeditions.IceAge;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab")
public abstract class IceToggleMixin extends GridLayoutTab {
    private IceToggleMixin(Component title) { super(title); }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tfcr$toggle(CreateWorldScreen parent, CallbackInfo ci) {
        var state = parent.getUiState();
        var toggle = CycleButton.onOffBuilder(state.getGameRules().getBoolean(IceAge.RULE))
            .withTooltip(on -> Tooltip.create(Component.translatable("gamerule.tfcrIceAge.description")))
            .create(0, 0, 210, 20, Component.translatable("gamerule.tfcrIceAge"),
                (button, value) -> state.getGameRules().getRule(IceAge.RULE).set(value, null));
        state.addListener(ui -> {
            toggle.active = !ui.isDebug();
            toggle.setValue(ui.getGameRules().getBoolean(IceAge.RULE));
        });
        this.layout.addChild(toggle, 4, 0);
    }
}
