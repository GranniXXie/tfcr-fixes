package com.tfcr.expeditions;

import java.util.function.IntSupplier;

/** Missing climate data makes Roxy use a null position like an inventory
 * preview. Restrict this exception to that one provider call on this thread. */
public final class WinterRoxySample {
    private static final ThreadLocal<Boolean> FALLBACK = new ThreadLocal<>();

    public static boolean active() {
        return FALLBACK.get() == Boolean.TRUE;
    }

    public static int sample(IntSupplier provider) {
        if (active()) return provider.getAsInt();
        FALLBACK.set(Boolean.TRUE);
        try {
            return provider.getAsInt();
        } finally {
            FALLBACK.remove();
        }
    }

    private WinterRoxySample() {}
}
