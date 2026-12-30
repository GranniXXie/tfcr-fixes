package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.QuartzSurvey;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.github.notenoughmail.precisionprospecting.items.ProspectorItem", remap = false)
abstract class QuartzSurveyMixin {
    @Shadow @Final private int cooldown;

    @Inject(method = "appendHoverText", at = @At("TAIL"), require = 1)
    private void tfcr$hint(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag,
                           CallbackInfo ci) {
        if (QuartzSurvey.accepts(stack)) lines.add(Component.translatable("tfcr_fixes.quartz.tip").withStyle(ChatFormatting.GRAY));
    }

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true, require = 1)
    private void tfcr$survey(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        var result = QuartzSurvey.use(context, cooldown);
        if (result != null) cir.setReturnValue(result);
    }
}
