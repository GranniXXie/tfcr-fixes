package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Cuisine TFC 1.4.2 redirects the two useOn deliveries only. Reuse its merged handler for use. */
@Pseudo
@Mixin(targets = "dev.xkmc.cuisinedelight.content.item.PlateItem", remap = false)
abstract class CuisineHeldPlateMixin {
    @Unique private static volatile Optional<MethodHandle> tfcr$heldPlateHandler;

    @WrapWithCondition(method = "use(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;",
        at = @At(value = "INVOKE", target = "Ldev/xkmc/cuisinedelight/content/item/PlateItem;giveBack(Lnet/minecraft/world/item/ItemStack;Ldev/xkmc/cuisinedelight/content/logic/CookedFoodData;Ldev/xkmc/cuisinedelight/content/item/PlateItem$ReturnTarget;)V"),
        require = 0, allow = 1)
    private boolean tfcr$serveHeldPlate(@Coerce Object plate, ItemStack meal, @Coerce Object cooked,
                                         @Coerce Object target) throws Throwable {
        var cached = tfcr$heldPlateHandler;
        if (cached == null) tfcr$heldPlateHandler = cached = tfcr$findPlateHandler();
        if (cached.isEmpty()) return true;
        // The redirect is an instance method with an additional explicit receiver argument.
        // Never retry delivery after calling it, even if inventory insertion throws.
        cached.get().invokeExact(plate, plate, meal, cooked, target);
        return false;
    }

    @Unique
    private static Optional<MethodHandle> tfcr$findPlateHandler() {
        var compat = ModList.get().getModContainerById("cuisinetfc");
        if (compat.isEmpty() || !"1.4.2-1.21.1".equals(compat.get().getModInfo().getVersion().toString()))
            return Optional.empty();
        try {
            // This code runs inside the transformed PlateItem. No accessibility override is needed.
            var lookup = MethodHandles.lookup();
            MethodHandle found = null;
            for (var m : lookup.lookupClass().getDeclaredMethods()) {
                if (Modifier.isStatic(m.getModifiers()) || !m.getName().startsWith("redirect$")
                        || !m.getName().endsWith("$usePlateTakeFood")) continue;
                var type = MethodType.methodType(m.getReturnType(), m.getParameterTypes());
                if (!type.descriptorString().equals("(Ldev/xkmc/cuisinedelight/content/item/PlateItem;Lnet/minecraft/world/item/ItemStack;Ldev/xkmc/cuisinedelight/content/logic/CookedFoodData;Ldev/xkmc/cuisinedelight/content/item/PlateItem$ReturnTarget;)V"))
                    continue;
                if (found != null) throw new IllegalStateException("Ambiguous Cuisine TFC handler");
                found = lookup.unreflect(m).asType(MethodType.methodType(void.class,
                        Object.class, Object.class, ItemStack.class, Object.class, Object.class));
            }
            if (found != null) return Optional.of(found);
            LogUtils.getLogger().warn("Cuisine TFC serving handler missing, keeping original hand-held delivery");
        } catch (IllegalAccessException | RuntimeException | LinkageError problem) {
            LogUtils.getLogger().warn("Cannot link Cuisine TFC serving handler, keeping original hand-held delivery", problem);
        }
        return Optional.empty();
    }
}
