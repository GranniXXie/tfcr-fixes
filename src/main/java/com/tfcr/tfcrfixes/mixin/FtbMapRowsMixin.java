package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.tfcrfixes.client.FtbMapRows;
import java.awt.image.BufferedImage;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbchunks.client.map.MapRegionData", remap = false)
public abstract class FtbMapRowsMixin {
    // This version only reads each of the five private, method-local images via
    // getRGB(x, y). Neither the images nor the row buffers escape read().
    @ModifyExpressionValue(method = "read()V", at = @At(value = "INVOKE",
        target = "Ljavax/imageio/ImageIO;read(Ljava/io/InputStream;)Ljava/awt/image/BufferedImage;"), require = 0)
    private BufferedImage tfcr$regionRow(BufferedImage image) {
        if (Boolean.getBoolean("tfcr.stockFtbMapRows")) return image;
        var mod = ModList.get().getModContainerById("ftbchunks").orElse(null);
        if (mod == null || !"2101.1.25".equals(mod.getModInfo().getVersion().toString())) return image;
        return FtbMapRows.view(image);
    }
}
