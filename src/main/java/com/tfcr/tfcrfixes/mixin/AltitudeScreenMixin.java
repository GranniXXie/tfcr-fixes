package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.FlightScale;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.Coerce;

/**
 * Only the editor changes scale. The actual circuit, clipboard, packet and
 * persistent data use the same build-height units as existing sensors.
 */
@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.altitude_sensor.AltitudeSensorScreen", remap = false)
public abstract class AltitudeScreenMixin extends Screen {
    @Shadow private float highSignal;
    @Shadow private float lowSignal;
    @Shadow @Final private LerpedFloat visualHighSignal;
    @Shadow @Final private LerpedFloat visualLowSignal;
    @Unique private int tfcr$bottom;
    @Unique private int tfcr$vanilla;
    @Unique private int tfcr$ceiling;
    @Unique private float tfcr$scale = 1.0f;
    @Unique private float tfcr$savedHigh;
    @Unique private float tfcr$savedLow;
    @Unique private float tfcr$startHigh;
    @Unique private float tfcr$startLow;
    @Unique private boolean tfcr$enabled;
    @Unique private Button tfcr$ground, tfcr$air, tfcr$space;

    protected AltitudeScreenMixin(Component title) { super(title); }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tfcr$readRange(CallbackInfo ci) {
        Level world = Minecraft.getInstance().level;
        if (world == null) return;
        tfcr$bottom = world.getMinBuildHeight();
        tfcr$vanilla = world.getMaxBuildHeight();
        tfcr$ceiling = tfcr$vanilla;
        tfcr$enabled = world.dimension() == Level.OVERWORLD || highSignal > 1 || lowSignal > 1;
        if (!tfcr$enabled) return;
        highSignal = FlightScale.bound(highSignal);
        lowSignal = FlightScale.bound(lowSignal);
        float largest = Math.max(highSignal, lowSignal);
        tfcr$range(largest <= 1 ? tfcr$vanilla :
                largest <= FlightScale.ratio(tfcr$bottom, tfcr$vanilla, FlightScale.CRUISE)
                ? FlightScale.CRUISE : FlightScale.TOP);
    }

    @Unique private float tfcr$raw(boolean high) {
        if (high) return highSignal == tfcr$startHigh ? tfcr$savedHigh : highSignal * tfcr$scale;
        return lowSignal == tfcr$startLow ? tfcr$savedLow : lowSignal * tfcr$scale;
    }

    @Unique private void tfcr$range(int top) {
        float h = tfcr$raw(true), l = tfcr$raw(false);
        float ratio = FlightScale.ratio(tfcr$bottom, tfcr$vanilla, top);
        if (Math.max(h, l) > ratio) return;
        tfcr$ceiling = top;
        tfcr$scale = ratio;
        tfcr$savedHigh = h;
        tfcr$savedLow = l;
        highSignal = tfcr$startHigh = h / ratio;
        lowSignal = tfcr$startLow = l / ratio;
        visualHighSignal.startWithValue(highSignal);
        visualLowSignal.startWithValue(lowSignal);
        tfcr$refresh();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void tfcr$controls(CallbackInfo ci) {
        if (!tfcr$enabled) return;
        int x = width / 2 + 39, y = height / 2 - 68;
        tfcr$ground = tfcr$preset(x, y, tfcr$vanilla);
        tfcr$air = tfcr$preset(x, y + 21, FlightScale.CRUISE);
        tfcr$space = tfcr$preset(x, y + 42, FlightScale.TOP);
        tfcr$nudgeRow(x, y + 74, true);
        tfcr$nudgeRow(x, y + 96, false);
        tfcr$refresh();
    }

    @Unique private Button tfcr$preset(int x, int y, int top) {
        return addRenderableWidget(Button.builder(Component.literal("Y " + top), b -> tfcr$range(top))
                .bounds(x, y, 82, 20).tooltip(Tooltip.create(Component.translatable("tfcr.altitude.scale"))).build());
    }

    @Unique private void tfcr$nudgeRow(int x, int y, boolean high) {
        for (int sign : new int[] { -1, 1 }) {
            String label = (high ? "15" : "0") + (sign < 0 ? " -" : " +");
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                int step = sign * (hasShiftDown() ? 10 : 1);
                int span = tfcr$ceiling - tfcr$bottom;
                if (high) {
                    highSignal = FlightScale.adjust(highSignal, span, step);
                    visualHighSignal.startWithValue(highSignal);
                } else {
                    lowSignal = FlightScale.adjust(lowSignal, span, step);
                    visualLowSignal.startWithValue(lowSignal);
                }
                tfcr$refresh();
            }).bounds(sign < 0 ? x : x + 42, y, 40, 20)
                    .tooltip(Tooltip.create(Component.translatable("tfcr.altitude.adjust", high ? 15 : 0))).build());
        }
    }

    @Inject(method = "updateValues", at = @At("TAIL"))
    private void tfcr$drag(double mouseX, double mouseY, CallbackInfo ci) { tfcr$refresh(); }

    @Unique private void tfcr$refresh() {
        if (tfcr$space == null) return;
        tfcr$mark(tfcr$ground, tfcr$vanilla);
        tfcr$mark(tfcr$air, FlightScale.CRUISE);
        tfcr$mark(tfcr$space, FlightScale.TOP);
        float needed = Math.max(tfcr$raw(true), tfcr$raw(false));
        tfcr$ground.active = tfcr$ceiling != tfcr$vanilla && needed <= 1;
        tfcr$air.active = tfcr$ceiling != FlightScale.CRUISE
                && needed <= FlightScale.ratio(tfcr$bottom, tfcr$vanilla, FlightScale.CRUISE);
        tfcr$space.active = tfcr$ceiling != FlightScale.TOP;
    }

    @Unique private void tfcr$mark(Button button, int top) {
        String text = "Y " + top;
        if (tfcr$ceiling == top) text = "[ " + text + " ]";
        if (!text.equals(button.getMessage().getString())) button.setMessage(Component.literal(text));
    }

    @Redirect(method = "renderWindow", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"),
            require = 2)
    private void tfcr$fitNumber(GuiGraphics graphics, Font font, String label, int x, int y, int color) {
        int width = font.width(label);
        if (width <= 21) {
            graphics.drawCenteredString(font, label, x, y, color);
            return;
        }
        float factor = 21f / width;
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x, y + (font.lineHeight - 1) * (1f - factor) * .5f, 0);
            pose.scale(factor, factor, 1);
            graphics.drawCenteredString(font, label, 0, 0, 0xFFFBE5B7);
        } finally {
            pose.popPose();
        }
    }

    @Redirect(method = "renderWindow", at = @At(value = "INVOKE",
            target = "Ldev/simulated_team/simulated/content/blocks/altitude_sensor/AltitudeSensorBlockEntity;toWorldHeight(F)F"),
            require = 2)
    private float tfcr$display(@Coerce Object sensor, float position) {
        return Math.round(tfcr$bottom + position * (tfcr$ceiling - tfcr$bottom));
    }

    @ModifyArgs(method = "onClose", at = @At(value = "INVOKE",
            target = "Ldev/simulated_team/simulated/network/packets/ConfigureAltitudeSensorPacket;<init>(Lnet/minecraft/core/BlockPos;FF)V"))
    private void tfcr$preserveSignal(Args args) {
        if (!tfcr$enabled) return;
        args.set(1, tfcr$raw(true));
        args.set(2, tfcr$raw(false));
    }
}
