package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.client.QuestPictures;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftblibrary.icon.ImageIcon", remap = false)
public abstract class QuestPictureMixin {
    @Shadow @Final public ResourceLocation texture;

    @Inject(method = "bindTexture", at = @At("TAIL"), require = 0)
    private void tfcr$onQuestPictureBound(CallbackInfo ci) {
        QuestPictures.used(texture);
    }
}
