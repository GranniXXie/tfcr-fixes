package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.expeditions.FrostedPlants;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.xuan.estfc.client.SnowTextureSwapModel", remap = false)
public abstract class FrostedPlantMixin implements FrostedPlants.LocalModel {
    @Final @Shadow private TextureAtlas atlas;
    @Unique private boolean tfcr$frosted;

    @Override public void tfcr$frost() { tfcr$frosted = true; }

    @ModifyExpressionValue(method = "swapQuads", at = @At(value = "INVOKE",
        target = "Lme/xuan/estfc/client/SnowTextureSwapModel;estfc$findSprite(Lnet/minecraft/client/renderer/texture/TextureAtlas;Ljava/lang/String;)Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite tfcr$plant(TextureAtlasSprite original) {
        return tfcr$frosted ? FrostedPlants.select(atlas, original) : original;
    }
}
