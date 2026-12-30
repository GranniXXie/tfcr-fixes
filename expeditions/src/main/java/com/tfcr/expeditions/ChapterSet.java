package com.tfcr.expeditions;

import net.minecraft.server.MinecraftServer;

/** A leftover chapter file must not restore a retired quest line on reload. */
public final class ChapterSet {
    public static boolean include(MinecraftServer server, String filename) {
        return switch (filename) {
            case "tfcr_yakutsk.snbt", "tfcr_winter.snbt", "tfcr_exodus.snbt" -> false;
            default -> true;
        };
    }

    private ChapterSet() {}
}
