package com.tfcr.tfcrfixes.client;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import net.createmod.catnip.gui.ScreenOpener;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import vazkii.patchouli.client.book.gui.GuiBookEntry;

/** Only installed on clients with Patchouli, Ponder and Ponderer Lib. */
public final class PagePonder {
    private static final ResourceLocation GUIDE = ResourceLocation.parse("tfc:field_guide");

    private PagePonder() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PagePonder::attach);
    }

    private static void attach(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof GuiBookEntry page) || !GUIDE.equals(page.book.id)) return;
        var entry = page.getEntry().getId();
        if (!entry.getNamespace().equals("tfc")) return;
        String item = switch (entry.getPath()) {
            case "metalworking/blast_furnace" -> "blast_furnace";
            case "metalworking/bloomery" -> "bloomery";
            case "mechanics/channels" -> "channel";
            case "metalworking/charcoal_forge" -> "powder/charcoal";
            case "food/decay" -> "ceramic/large_vessel";
            case "getting_started/firepit" -> "firepit";
            case "crafting/glassworking" -> "blowpipe";
            case "getting_started/pit_kiln" -> "straw";
            case "getting_started/primitive_alloys" -> "metal/ingot/bronze";
            case "getting_started/primitive_anvils" -> "rock/anvil/gabbro";
            case "metalworking/prospecting" -> "metal/propick/copper";
            case "core_mechanics/support_beams" -> "wood/support/oak";
            default -> null;
        };
        if (item == null) return;
        var target = ResourceLocation.fromNamespaceAndPath("tfc", item);
        if (!PonderIndex.getSceneAccess().doScenesExistForId(target)) return;

        var text = Component.translatable("tfcr_fixes.guide.ponder");
        int width = Minecraft.getInstance().font.width(text) + 22;
        String id = "tfc_" + entry.getPath().substring(entry.getPath().lastIndexOf('/') + 1);
        page.addRenderableWidget(Button.builder(text, button -> open(page, target, id, button))
            .bounds((page.width - width) / 2, Math.max(0, page.bookTop - 20), width, 17)
            .tooltip(Tooltip.create(Component.translatable("tfcr_fixes.guide.ponder_tip")))
            .build());
    }

    private static void open(GuiBookEntry page, ResourceLocation item, String id, Button button) {
        // Compile only after the click. Never retain a PonderLevel or a reference to a world here.
        try {
            var scenes = new ArrayList<>(PonderIndex.getSceneAccess().compile(item));
            scenes.removeIf(scene -> !matches(scene.getId(), id));
            if (!scenes.isEmpty()) {
                Minecraft.getInstance().setScreen(new FieldGuidePonder(scenes, page));
                return;
            }
        } catch (RuntimeException ex) {
            LogUtils.getLogger().warn("Could not load field guide scene {}", id, ex);
        }
        button.active = false;
        button.setTooltip(Tooltip.create(Component.translatable("tfcr_fixes.guide.no_scene")));
    }

    private static boolean matches(ResourceLocation scene, String id) {
        return scene.getNamespace().equals("ponderer") && (scene.getPath().equals(id) || scene.getPath().startsWith(id + "_"));
    }

    private static final class FieldGuidePonder extends PonderUI {
        private final GuiBookEntry parent;

        FieldGuidePonder(List<PonderScene> scenes, GuiBookEntry parent) {
            super(scenes);
            this.parent = parent;
        }

        @Override
        public void onClose() {
            ScreenOpener.clearStack();
            Minecraft.getInstance().setScreen(parent);
        }
    }
}
