package com.tfcr.tfcrfixes.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.neoforged.fml.ModList;

/** Link the delegate's existing light query once. Never retain a level, a position or a light result. */
public final class DynamicLightQuery {
    private record Link(Method source, MethodHandle call) {}

    private final MethodHandle initialize;
    private final VarHandle source, receiver;
    private volatile Link linked;

    public static DynamicLightQuery connect(MethodHandles.Lookup lookup) {
        if (Boolean.getBoolean("tfcr.stockLightQuery")) return null;
        if (!"fr0nick.sabledynlights.lamb.LambDynLightsDelegate".equals(lookup.lookupClass().getName())) return null;
        try {
            var mod = ModList.get().getModContainerById("sabledynlights");
            if (mod.isEmpty() || !"2.0.1".equals(mod.get().getModInfo().getVersion().toString())) return null;
            return new DynamicLightQuery(lookup);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    private DynamicLightQuery(MethodHandles.Lookup lookup) throws ReflectiveOperationException {
        Class<?> owner = lookup.lookupClass();
        initialize = lookup.findStatic(owner, "ensureInitialized", MethodType.methodType(void.class));
        source = lookup.findStaticVarHandle(owner, "getDynamicLightLevelMethod", Method.class);
        receiver = lookup.findStaticVarHandle(owner, "ldlInstance", Object.class);
    }

    private static Link link(Method method) {
        if (method.getReturnType() == double.class) {
            try {
                var type = MethodType.methodType(double.class, Object.class, BlockPos.class);
                return new Link(method, MethodHandles.publicLookup().unreflect(method).asType(type));
            } catch (IllegalAccessException | RuntimeException | LinkageError ignored) {
                // Continue using the original delegate for this signature.
            }
        }
        return new Link(method, null);
    }

    /** -1 selects the original implementation. Valid block light is 0 through 15. */
    public int query(BlockPos pos) throws Throwable {
        initialize.invokeExact();
        Object target = receiver.get();
        Method method = (Method) source.get();
        if (pos == null || target == null || method == null) return 0;
        Link current = linked;
        if (current == null || current.source != method) linked = current = link(method);
        if (current.call == null) return -1;
        try {
            double light = (double) current.call.invokeExact(target, pos);
            return Math.clamp(Math.round(light), 0, 15);
        } catch (Throwable ignored) {
            // Method.invoke wrapped a failing target in InvocationTargetException. The delegate returned zero.
            return 0;
        }
    }
}
