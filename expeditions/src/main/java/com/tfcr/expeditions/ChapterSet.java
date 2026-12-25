package com.tfcr.expeditions;

import net.minecraft.server.MinecraftServer;

/** Both files stay on disk. FTB indexes, saves and sends only the world's itinerary. */
public final class ChapterSet {
    public static boolean include(MinecraftServer server, String filename) {
        return switch (filename) {
            case "tfcr_yakutsk.snbt" -> !IceAge.active(server) && Survey.site(server) != null;
            case "tfcr_winter.snbt" -> IceAge.active(server);
            default -> true;
        };
    }

    private ChapterSet() {}
}
