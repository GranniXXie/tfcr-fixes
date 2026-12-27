package com.tfcr.tfcrfixes.client;

import java.lang.ref.WeakReference;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Refresh leaves after large calendar jumps. Only ask for sections we already have. */
public final class CalendarLeaves {
    private WeakReference<ClientLevel> world = new WeakReference<>(null);
    private long day;
    private int ticks, delay, cursor, side, originX, originZ;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(new CalendarLeaves()::tick);
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD || mc.player == null) {
            world.clear();
            return;
        }
        if (mc.isPaused()) return;
        if (world.get() != level) {
            world = new WeakReference<>(level);
            ticks = delay = side = 0;
            day = Math.floorDiv(Calendars.CLIENT.getCalendarTicks(), 24000L);
        }
        if (++ticks % 20 == 0) {
            long now = Math.floorDiv(Calendars.CLIENT.getCalendarTicks(), 24000L);
            if (now < day || now > day + 1) {
                delay = 40;
                side = 0;
            }
            day = now;
        }
        if (delay > 0 && --delay == 0) {
            int radius = Math.min(12, mc.options.getEffectiveRenderDistance());
            originX = mc.player.chunkPosition().x - radius;
            originZ = mc.player.chunkPosition().z - radius;
            side = radius * 2 + 1;
            cursor = 0;
            level.clearTintCaches();
        }
        for (int n = 0; n < 4 && cursor < side * side; n++, cursor++) {
            int x = originX + cursor % side;
            int z = originZ + cursor / side;
            var chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            var sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                var section = sections[i];
                if (!section.hasOnlyAir() && section.maybeHas(state -> state.is(BlockTags.LEAVES))) {
                    mc.levelRenderer.setSectionDirty(x, level.getSectionYFromSectionIndex(i), z);
                }
            }
        }
    }
}
