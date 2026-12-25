package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.AreaSlots;
import java.util.function.Supplier;
import net.dries007.tfc.world.chunkdata.RegionChunkDataGenerator;
import net.dries007.tfc.world.layer.framework.Area;
import net.dries007.tfc.world.layer.framework.ConcurrentArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = {ConcurrentArea.class, RegionChunkDataGenerator.class}, remap = false)
public abstract class GeneratedAreaMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Ljava/lang/ThreadLocal;withInitial(Ljava/util/function/Supplier;)Ljava/lang/ThreadLocal;"))
    private static ThreadLocal<Area> tfcr$scopeLayerToGenerator(Supplier<Area> factory) {
        return AreaSlots.create(factory);
    }
}
