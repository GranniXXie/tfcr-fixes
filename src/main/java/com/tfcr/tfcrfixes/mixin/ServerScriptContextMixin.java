package com.tfcr.tfcrfixes.mixin;

import dev.latvian.mods.kubejs.script.KubeJSContext;
import dev.latvian.mods.kubejs.script.KubeJSContextFactory;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * In Rhino 2101.2.8 enter() stores a Context in an instance ThreadLocal. The
 * context holds its factory, which owns that very ThreadLocal. A long-lived
 * reload worker can therefore root every old script manager and class table.
 *
 * Keep the same context per (active factory, thread). The strong owner is the
 * factory alone. Worker threads cache weak shortcuts and do not keep a dead
 * manager alive. Nothing is cleared on a concurrent reload or on a task switch.
 */
@Mixin(value = KubeJSContextFactory.class, remap = false)
public abstract class ServerScriptContextMixin extends ContextFactory {
    @Shadow @Final public ScriptManager manager;
    @Shadow @Override protected abstract KubeJSContext createContext();

    @Unique private static final boolean tfcr$stockContexts = Boolean.getBoolean("tfcr.stockScriptContexts");
    @Unique private final Map<Thread, Context> tfcr$active = new WeakHashMap<>();
    @Unique private final ThreadLocal<WeakReference<Context>> tfcr$local = new ThreadLocal<>();

    @Override
    public Context enter() {
        if (tfcr$stockContexts || !manager.scriptType.isServer()) return super.enter();
        WeakReference<Context> ref = tfcr$local.get();
        Context current = ref == null ? null : ref.get();
        if (current == null) {
            current = createContext();
            synchronized (tfcr$active) {
                tfcr$active.put(Thread.currentThread(), current);
            }
            tfcr$local.set(new WeakReference<>(current));
        }
        return current;
    }
}
