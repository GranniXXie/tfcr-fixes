package com.tfcr.expeditions;

import java.util.Iterator;
import net.dries007.tfc.common.blocks.soil.ConnectedGrassBlock;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/** Client-only. The same phase drives the vegetation, snow and distant terrain. */
@EventBusSubscriber(modid = Expeditions.ID, value = Dist.CLIENT)
public final class WinterTints {
    static { com.tfcr.tfcrfixes.client.SeasonalDistance.bindWinterStage(WinterTints::stage); }
    public static final int GRASS = 1, HERB = 2, BROADLEAF = 3, NEEDLE = 4;
    private static volatile int phase;
    private static Iterator<BlockPos.MutableBlockPos> pending;

    // The worker threads never read a calendar or query climate data.
    public static int stage() {
        int value = phase;
        if (value == 0 || !IceAge.storyVisible()) return 0;
        var level = Minecraft.getInstance().level;
        return level != null && level.dimension() == Level.OVERWORLD ? value : 0;
    }

    static int stageFor(long left) {
        if (left < 0) return 0;
        float loss = WinterClock.penalty(WinterClock.LIMIT - left);
        return loss < 5 ? 0 : loss < 11 ? 1 : loss < 19 ? 2 : loss < 30 ? 3 : loss < 60 ? 4 : 5;
    }

    // TFC multiplies these RGB values by textured blades and leaf detail.
    // Preserve local luminance differences even once the last green is gone.
    private static final int[] WEIGHT = {0, 92, 177, 234, 250, 256};
    private static final int[][] COLORS = {
        {},
        {0, 0xB2A35D, 0xC1A15A, 0xBC9F6C, 0xB3AA95, 0xB7BBC1},
        {0, 0xBDA45A, 0xD0AB60, 0xCDAE78, 0xC4B69B, 0xC7C5BF},
        {0, 0xA98443, 0xA76F38, 0x92633F, 0x82634E, 0x827065},
        {0, 0x607A56, 0x54735C, 0x516E64, 0x566F70, 0x637880}
    };

    public static int tintAt(int argb, int kind, BlockPos pos) {
        return pos == null && !WinterRoxySample.active() ? argb : tint(argb, kind, stage());
    }

    public static int tint(int argb, int kind, int stage) {
        if (stage <= 0 || stage >= WEIGHT.length || kind < GRASS || kind > NEEDLE
                || argb == -1 || argb == 0) return argb;
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        int shade = ((54 * r + 183 * g + 19 * b) - 32768) * 3 >> 11;
        int color = COLORS[kind][stage], weight = WEIGHT[stage];
        return (argb & 0xFF000000)
            | mix(r, (color >> 16) + shade, weight) << 16
            | mix(g, (color >> 8 & 255) + shade, weight) << 8
            | mix(b, (color & 255) + shade, weight);
    }

    private static int mix(int from, int to, int weight) {
        return from + (((to - from) * weight + 128) >> 8);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void tick(ClientTickEvent.Post event) {
        if (phase == 0 && pending == null && !IceAge.storyVisible()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) {
            reset();
            return;
        }
        var player = mc.player;
        if (player == null || player.level() != level) return;
        int next = stageFor(IceAge.clientTimeLeft(Calendars.CLIENT.getCalendarTicks()));
        if (phase != next) {
            phase = next;
            var center = player.chunkPosition();
            pending = BlockPos.spiralAround(new BlockPos(center.x, 0, center.z),
                mc.options.getEffectiveRenderDistance() + 1, Direction.EAST, Direction.SOUTH).iterator();
        }
        if (pending == null) return;
        // A single centre-out pass per transition, including retiring winter.
        // Never request a chunk, reset the renderer or walk individual blocks.
        for (int budget = 12; budget > 0 && pending.hasNext(); budget--) {
            var pos = pending.next();
            int x = pos.getX(), z = pos.getZ();
            var chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
            if (chunk == null) continue;
            var sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                var section = sections[i];
                if (!section.hasOnlyAir() && section.maybeHas(WinterTints::vegetation))
                    mc.levelRenderer.setSectionDirty(x, level.getSectionYFromSectionIndex(i), z);
            }
        }
        if (!pending.hasNext()) pending = null;
    }

    private static boolean vegetation(BlockState state) {
        if (state.getBlock() instanceof ConnectedGrassBlock) return true;
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals("tfc") && !id.getNamespace().equals("afc")) return false;
        String path = id.getPath();
        return path.startsWith("plant/") || path.startsWith("wood/leaves/")
            || path.startsWith("wood/fallen_leaves/") || path.startsWith("wild_crop/");
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) reset();
    }

    private static void reset() {
        phase = 0;
        pending = null;
    }

    private WinterTints() {}
}
