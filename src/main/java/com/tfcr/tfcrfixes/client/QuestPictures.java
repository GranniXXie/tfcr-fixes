package com.tfcr.tfcrfixes.client;

import java.util.LinkedHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** FTB binds these PNGs by resource location on every draw. Keep the most recent pages. */
public final class QuestPictures {
    private static final int BUDGET = 32;
    private static int usedUnits;
    private static final LinkedHashSet<ResourceLocation> recent = new LinkedHashSet<>();

    private QuestPictures() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(QuestPictures::trim);
    }

    public static void used(ResourceLocation id) {
        if (id != null && id.getNamespace().equals("kubejs") && id.getPath().startsWith("textures/quests/")
                && id.getPath().endsWith(".png")) {
            if (recent.add(id)) usedUnits += units(id);
            else recent.addLast(id);
        }
    }

    // The older workshop pages use 1280 x 720 originals. Most atlas shots
    // are 640 or 800 wide. Charge by series instead of polling the GPU.
    private static int units(ResourceLocation id) {
        return id.getPath().startsWith("textures/quests/workshop/") ? 3 : 1;
    }

    // Wait until the drawing pass has finished. Never free shared atlases, dynamic
    // textures or a missing-image placeholder. The next bind reloads an evicted PNG.
    private static void trim(ClientTickEvent.Post event) {
        if (usedUnits <= BUDGET) return;
        var textures = Minecraft.getInstance().getTextureManager();
        while (usedUnits > BUDGET) {
            var id = recent.removeFirst();
            usedUnits -= units(id);
            var texture = textures.getTexture(id, null);
            if (texture != null && texture.getClass() == SimpleTexture.class) textures.release(id);
        }
    }
}
