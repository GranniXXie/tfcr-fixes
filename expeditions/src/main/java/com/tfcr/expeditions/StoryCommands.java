package com.tfcr.expeditions;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

final class StoryCommands {
    private StoryCommands() {}

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tfcrstory")
            .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
            .then(Commands.literal("on").requires(StoryCommands::admin)
                .executes(ctx -> select(ctx.getSource(), true)))
            .then(Commands.literal("off").requires(StoryCommands::admin)
                .executes(ctx -> select(ctx.getSource(), false))));
    }

    // The owner must be able to opt out in a no-cheats singleplayer save.
    // The FTB link uses the player's own command source, including on dedicated servers.
    private static boolean admin(CommandSourceStack src) {
        var server = src.getServer();
        return src.hasPermission(2) || (!server.isDedicatedServer() && src.getEntity() instanceof ServerPlayer p
            && server.isSingleplayerOwner(p.getGameProfile()));
    }

    private static int select(CommandSourceStack src, boolean story) {
        IceAge.select(src.getServer(), story);
        return status(src);
    }

    private static int status(CommandSourceStack src) {
        String key = IceAge.exodus(src.getServer()) ? "story.on" : "story.off";
        src.sendSuccess(() -> Expeditions.text(key), false);
        return 1;
    }
}
