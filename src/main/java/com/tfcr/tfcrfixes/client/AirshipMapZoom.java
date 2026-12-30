package com.tfcr.tfcrfixes.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/** Read the scale already computed by each CAAL fullscreen pass. Client render thread only. */
public final class AirshipMapZoom {
    private static final String CAAL = "create_aeronautics_automated_logistics";
    private static final boolean ENABLED = !Boolean.getBoolean("tfcr.stockAirshipZoom")
        && version(CAAL, "0.7.0")
        && !ModList.get().isLoaded("xaerominimap") && !ModList.get().isLoaded("xaeroworldmap");
    private static final boolean FTB = ENABLED && version("ftbchunks", "2101.1.25")
        && version("ftblibrary", "2101.1.41");
    private static final boolean JOURNEY = ENABLED && version("journeymap", "1.21.1-6.0.11");
    private static final String WRAPPER = "dev.ftb.mods.ftblibrary.ui.ScreenWrapper";
    private static final String FULLSCREEN = "journeymap.client.ui.fullscreen.Fullscreen";
    // The two stock renderers read scale immediately before iterating their markers.
    // Never retain an actual screen or world. A missed hook on the other map cannot
    // reuse the last result, since the required concrete screen class is different.
    private static String overview;

    private static boolean version(String id, String expected) {
        var mod = ModList.get().getModContainerById(id).orElse(null);
        return mod != null && expected.equals(mod.getModInfo().getVersion().toString());
    }

    public static int ftb(int tile) {
        // 32 chunks per FTB region. Both maps use the same <= 4 GUI pixels/chunk threshold.
        overview = FTB && tile > 0 && tile <= 128 ? WRAPPER : null;
        return tile;
    }

    public static double journey(double block) {
        overview = null;
        if (JOURNEY && block > 0.0) {
            var w = Minecraft.getInstance().getWindow();
            if (w.getGuiScaledWidth() > 0 && 16.0 * block * w.getGuiScaledWidth() <= 4.0 * w.getScreenWidth()) {
                overview = FULLSCREEN;
            }
        }
        return block;
    }

    public static ResourceLocation center(ResourceLocation texture, GuiGraphics graphics) {
        if (overview == null || !CAAL.equals(texture.getNamespace()) ||
                !"textures/gui/blimp.png".equals(texture.getPath())) return texture;
        var screen = Minecraft.getInstance().screen;
        if (screen == null || !overview.equals(screen.getClass().getName())) return texture;
        // CAAL has already applied round(28 * userScale) / 56 in a pushed pose.
        // Keep its exact texture-space center at (28,28), even with odd icon widths.
        // The caller pops this pose before drawing its label at the original position.
        var pose = graphics.pose();
        pose.translate(14.0f, 14.0f, 0.0f);
        pose.scale(0.5f, 0.5f, 1.0f);
        return texture;
    }

    private AirshipMapZoom() {}
}
