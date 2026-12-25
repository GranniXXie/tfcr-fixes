package com.tfcr.tfcrfixes.client;

/** Voxy 0.2.16 keeps 256 KiB per cached section. Leave live sections and the save queue alone. */
public final class SectionBudget {
    private static final long MIB = Runtime.getRuntime().maxMemory() >> 20;
    private static final boolean STOCK = Boolean.getBoolean("tfcr.stockVoxyCache");

    private SectionBudget() {}

    public static int sections(int original) {
        if (STOCK || MIB > 6144) return original;
        return Math.min(original, MIB <= 4096 ? 160 : MIB <= 5120 ? 512 : 1024);
    }

    public static int arrays(int original) {
        if (STOCK || MIB > 6144) return original;
        return Math.min(original, MIB <= 4096 ? 48 : MIB <= 5120 ? 96 : 192);
    }
}
