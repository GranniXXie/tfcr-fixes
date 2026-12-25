package com.tfcr.fieldnotes;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

final class NotebookClient {
    static final KeyMapping KEY = new KeyMapping("key.tfcr_field_notes.open", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_PERIOD, "key.categories.tfcr_field_notes");
    private NotebookClient() {}

    static void init(IEventBus bus) {
        TrailClient.init(bus);
        bus.addListener(NotebookClient::keys);
        NeoForge.EVENT_BUS.addListener(NotebookClient::tick);
        FieldNotes.display = pages -> {
            var mc = Minecraft.getInstance();
            if (mc.screen == null && mc.level != null && mc.player != null && mc.player.isAlive())
                mc.setScreen(new NotebookScreen(pages));
        };
    }

    private static void keys(RegisterKeyMappingsEvent event) { event.register(KEY); }

    private static void tick(ClientTickEvent.Post event) {
        if (!KEY.consumeClick()) return;
        var mc = Minecraft.getInstance();
        if (mc.screen == null && mc.player != null && mc.level != null && mc.getConnection() != null)
            PacketDistributor.sendToServer(new FieldNotes.Open(Screen.hasShiftDown()));
    }
}
