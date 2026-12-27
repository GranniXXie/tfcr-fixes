package com.tfcr.tfcrfixes;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** The marker exists only for the synchronous dropResources call inside a real snow melt. */
@EventBusSubscriber(modid = TFCRFixes.MODID)
public final class SnowThermalMelt {
    // Opt in only in an isolated test until placement-through-pickup conservation is verified.
    private static final boolean RESTORE_ORE = !Boolean.getBoolean("tfcr.disableDrySnowOreRecovery")
            && ModList.get().getModContainerById("tfc")
                    .filter(mod -> "4.2.16".equals(mod.getModInfo().getVersion().toString())).isPresent();
    private static final ThreadLocal<SnowThermalMelt> ACTIVE = new ThreadLocal<>();
    private final ServerLevel level;
    private final BlockState state;
    private final BlockPos origin;
    private BlockDropsEvent observed;
    private boolean emptyProposal;

    private SnowThermalMelt(ServerLevel level, BlockPos pos, BlockState state) {
        this.level = level;
        this.state = state;
        // NeoForge 21.1.268 passes this exact object through CommonHooks to BlockEvent.
        // A second drop at equal coordinates does not inherit our marker.
        origin = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getState().getBlock() instanceof SnowLayerBlock)) return;
        var melt = ACTIVE.get();
        if (melt == null || event.getLevel() != melt.level
                || event.getPos() != melt.origin || event.getState() != melt.state
                || event.getBreaker() != null || !event.getTool().isEmpty() || event.getBlockEntity() != null) return;
        if (melt.observed != null) {
            melt.emptyProposal = false; // ambiguous nested event, never grant a second outcome
            return;
        }
        melt.observed = event;
        melt.emptyProposal = event.getDrops().isEmpty();
        if (melt.state.is(Blocks.SNOW)) {
            event.getDrops().removeIf(item -> item.getItem().is(Items.SNOWBALL)
                    && item.getItem().getComponentsPatch().isEmpty());
        }
    }

    public static boolean handle(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getServer().isSameThread()) return false;
        boolean vanilla = state.is(Blocks.SNOW);
        if (!vanilla && !RESTORE_ORE) return false;
        BuriedOre ore = vanilla ? null : BuriedOre.read(level, pos, state);
        if (!vanilla && ore == null) return false;
        if (level.getBlockState(pos) != state) return true; // stale random tick

        var melt = new SnowThermalMelt(level, pos, state);
        var previous = ACTIVE.get();
        ACTIVE.set(melt);
        try {
            Block.dropResources(state, level, melt.origin);
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }

        // Never remove a replacement installed during a drop callback.
        if (level.getBlockState(pos) != state) return true;
        if (ore != null) {
            if (!ore.stillPresent(level, pos)) return true;
            var event = melt.observed;
            // Read the final list AFTER all listeners and spawning. Do not pay twice.
            if (event != null && melt.emptyProposal && !event.isCanceled() && event.getDrops().isEmpty()) {
                ore.uncover(level, pos, state);
                return true;
            }
        }
        level.removeBlock(pos, false);
        return true;
    }
}
