package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tfcr.tfcrfixes.client.DynamicLightQuery;
import java.lang.invoke.MethodHandles;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "fr0nick.sabledynlights.lamb.LambDynLightsDelegate", remap = false)
public abstract class DynamicLightQueryMixin {
    @Unique private static final DynamicLightQuery tfcr$lightQuery =
        DynamicLightQuery.connect(MethodHandles.lookup());

    @WrapMethod(method = "getDynamicLightLevel(Lnet/minecraft/core/BlockPos;)I", require = 0)
    private static int tfcr$queryLight(BlockPos pos, Operation<Integer> original) throws Throwable {
        int level = tfcr$lightQuery == null ? -1 : tfcr$lightQuery.query(pos);
        return level >= 0 ? level : original.call(pos);
    }
}
