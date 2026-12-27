package com.tfcr.tfcrfixes;

import java.util.IdentityHashMap;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

/** Tavern 1.0.0. Keep the locator's cube and its tie break. Never request chunks for a scan. */
public final class VineSearch {
    private static final String TAVERN = "kaleidoscopetfctavern";
    private static final String KEY = "tfcr_fixes.vine.";
    private static final int RANGE = 64;
    private final BlockPos origin;
    private final IdentityHashMap<Block, String> targets = new IdentityHashMap<>();
    private BlockPos best;
    private String variety;
    private int distanceSquared = Integer.MAX_VALUE;

    private VineSearch(BlockPos origin) {
        this.origin = origin;
        for (String colour : new String[]{"purple", "red", "white", "green"}) {
            add("wild_grapevine_" + colour, colour);
        }
        add("tfc_grapevine_trellis", "trellis");
    }

    private void add(String id, String name) {
        BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(TAVERN, id))
                .ifPresent(block -> targets.put(block, name));
    }

    public static boolean run(ServerLevel level, Player player) {
        if (Boolean.getBoolean("tfcr.stockVineLocator") || !level.getServer().isSameThread()) return false;
        var mod = ModList.get().getModContainerById(TAVERN);
        if (mod.isEmpty() || !"1.0.0-neoforge+mc1.21.1".equals(mod.get().getModInfo().getVersion().toString())) return false;
        var search = new VineSearch(player.blockPosition());
        if (search.targets.size() != 5) return false;
        search.send(level, player);
        return true;
    }

    private void send(ServerLevel level, Player player) {
        int minX = SectionPos.blockToSectionCoord(origin.getX() - RANGE);
        int minZ = SectionPos.blockToSectionCoord(origin.getZ() - RANGE);
        int maxX = SectionPos.blockToSectionCoord(origin.getX() + RANGE);
        int maxZ = SectionPos.blockToSectionCoord(origin.getZ() + RANGE);
        boolean partial = false;
        Predicate<BlockState> vine = state -> targets.containsKey(state.getBlock());
        var chunks = level.getChunkSource();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                var chunk = chunks.getChunkNow(x, z);
                // The predicate overload skips sections whose palette has no matching block.
                if (chunk == null) partial = true;
                else chunk.findBlocks(vine, this::accept);
            }
        }
        if (best == null) {
            player.sendSystemMessage(Component.translatable(KEY + "none").withStyle(ChatFormatting.RED));
        } else {
            player.sendSystemMessage(Component.translatable(KEY + "found", Component.translatable(KEY + variety))
                    .withStyle(ChatFormatting.GREEN));
            player.sendSystemMessage(Component.translatable(KEY + "pos", best.getX(), best.getY(), best.getZ())
                    .withStyle(ChatFormatting.YELLOW));
            player.sendSystemMessage(Component.translatable(KEY + "distance", (int) Math.sqrt(distanceSquared))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (partial) {
            player.sendSystemMessage(Component.translatable(KEY + "partial").withStyle(ChatFormatting.GRAY));
        }
    }

    private void accept(BlockPos pos, BlockState state) {
        int dx = pos.getX() - origin.getX(), dy = pos.getY() - origin.getY(), dz = pos.getZ() - origin.getZ();
        if (Math.abs(dx) > RANGE || Math.abs(dy) > RANGE || Math.abs(dz) > RANGE) return;
        int d = dx * dx + dy * dy + dz * dz;
        if (d < distanceSquared || (d == distanceSquared && earlier(pos, best))) {
            // findBlocks reuses a mutable cursor.
            best = pos.immutable();
            distanceSquared = d;
            variety = targets.get(state.getBlock());
        }
    }

    private static boolean earlier(BlockPos a, BlockPos b) {
        if (a.getX() != b.getX()) return a.getX() < b.getX();
        if (a.getY() != b.getY()) return a.getY() < b.getY();
        return a.getZ() < b.getZ();
    }
}
