package com.tfcr.expeditions;

import net.minecraft.server.MinecraftServer;

/** Filter the Ice Age chapter and ignore the retired survey file on upgraded clients. */
public final class ChapterSet {
    public static boolean include(MinecraftServer server, String filename) {
        return switch (filename) {
            case "tfcr_yakutsk.snbt" -> false;
            case "tfcr_winter.snbt" -> IceAge.active(server) && !IceAge.exodus(server);
            case "tfcr_exodus.snbt" -> IceAge.exodus(server);
            default -> true;
        };
    }

    private ChapterSet() {}
}
