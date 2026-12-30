package com.tfcr.tfcrfixes;

import dev.ryanhcode.sable.Sable;
import java.util.function.Predicate;
import net.dries007.tfc.util.Helpers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Optional survey with a mineral prospector. Only the loaded, generated height band is sampled. */
public final class QuartzSurvey {
    private static final TagKey<Item> PICKS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("precisionprospecting", "tools/mineral_prospector"));
    private static final ResourceLocation POWDER = ResourceLocation.fromNamespaceAndPath("tfc", "powder/charcoal");
    private static final ResourceLocation BUDDING = ResourceLocation.fromNamespaceAndPath("tfc_ie_addon", "mineral/budding_quartz");
    private static final String KEY = "tfcr_fixes.quartz.";
    private static final int RADIUS = 64;

    private int closest = RADIUS * RADIUS + 1;
    private int top = Integer.MIN_VALUE;
    private boolean incomplete;

    private QuartzSurvey() {}

    public static boolean accepts(ItemStack stack) {
        return stack.is(PICKS) && BuiltInRegistries.BLOCK.containsKey(BUDDING);
    }

    /** Return null for every ordinary prospecting action, including sneaking without the powder. */
    public static InteractionResult use(UseOnContext context, int cooldown) {
        var player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown() || context.getHand() != InteractionHand.MAIN_HAND
                || context.getLevel().dimension() != Level.OVERWORLD || !accepts(context.getItemInHand())
                || !POWDER.equals(BuiltInRegistries.ITEM.getKey(player.getOffhandItem().getItem()))) return null;
        Block target = BuiltInRegistries.BLOCK.get(BUDDING);
        BlockPos pos = context.getClickedPos();
        if (Sable.HELPER.isInPlotGrid(context.getLevel(), pos.getX() >> 4, pos.getZ() >> 4)) return null;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        var tool = context.getItemInHand();
        if (!level.getServer().isSameThread() || player.isSpectator() || player.getCooldowns().isOnCooldown(tool.getItem()))
            return InteractionResult.FAIL;

        var survey = new QuartzSurvey();
        survey.search(level, pos, target);
        player.getCooldowns().addCooldown(tool.getItem(), cooldown);
        boolean found = survey.top != Integer.MIN_VALUE;
        if (found || !survey.incomplete) Helpers.damageItem(tool, player, context.getHand());
        player.displayClientMessage(survey.message().withStyle(found ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
        if (found) player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1F);
        return InteractionResult.CONSUME;
    }

    private MutableComponent message() {
        if (top == Integer.MIN_VALUE) return Component.translatable(KEY + (incomplete ? "partial" : "none"));
        String band = closest <= 16 * 16 ? "near" : closest <= 32 * 32 ? "middle" : "far";
        String depth = top < -24 ? "deep" : top < 8 ? "lower" : "upper";
        return Component.translatable(KEY + band, Component.translatable(KEY + depth));
    }

    private void search(ServerLevel level, BlockPos origin, Block target) {
        // TFC-IE-Crossover 2.2.0 samples centers at -48..32, then tries offsets up to 16.
        int low = Math.max(-64, level.getMinBuildHeight());
        int high = Math.min(48, Math.min(origin.getY(), level.getMaxBuildHeight() - 1));
        if (high < low) return;
        int x = origin.getX(), z = origin.getZ();
        Predicate<BlockState> match = state -> state.is(target);
        for (int cx = (x - RADIUS) >> 4; cx <= (x + RADIUS) >> 4; cx++) {
            int dx = (cx << 4) - x;
            for (int cz = (z - RADIUS) >> 4; cz <= (z + RADIUS) >> 4; cz++) {
                int dz = (cz << 4) - z;
                int nearX = Math.clamp(0, dx, dx + 15), nearZ = Math.clamp(0, dz, dz + 15);
                if (nearX * nearX + nearZ * nearZ > Math.min(closest, RADIUS * RADIUS)) continue;
                var chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    incomplete = true;
                    continue;
                }
                for (int sy = high >> 4; sy >= (low >> 4); sy--) {
                    var section = chunk.getSection(level.getSectionIndex(sy << 4));
                    if (!section.hasOnlyAir() && section.maybeHas(match)) {
                        scan(section, dx, dz, sy << 4, low, high, target);
                    }
                }
            }
        }
    }

    private void scan(LevelChunkSection section, int dx, int dz, int y0, int low, int high, Block target) {
        // A palette can retain removed states. Confirm a live block and prefer the highest on ties.
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int d = (dx + x) * (dx + x) + (dz + z) * (dz + z);
                if (d > RADIUS * RADIUS || d > closest) continue;
                for (int y = Math.min(high, y0 + 15); y >= Math.max(low, y0); y--) {
                    if (d == closest && y <= top) break;
                    if (section.getBlockState(x, y & 15, z).is(target)) {
                        closest = d;
                        top = y;
                        break;
                    }
                }
            }
        }
    }
}
