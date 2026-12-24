package com.tfcr.tfcrfixes.client;

import java.util.Locale;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.neoforged.fml.ModList;

/** Keep the optional Iris API out of the server and shader-free client paths. */
public final class BlissSky {
    private BlissSky() {}

    public static boolean isActive() {
        return ModList.get().isLoaded("iris") && WithIris.active();
    }

    private static final class WithIris {
        private static String lastPack;
        private static boolean bliss;

        static boolean active() {
            if (!IrisApi.getInstance().isShaderPackInUse()) return false;
            // Check on the render thread, including after a pack switch in the menu.
            String name = Iris.getCurrentPackName();
            if (name == null) return false;
            if (!name.equals(lastPack)) {
                lastPack = name;
                bliss = name.toLowerCase(Locale.ROOT).contains("bliss");
            }
            return bliss;
        }
    }
}
