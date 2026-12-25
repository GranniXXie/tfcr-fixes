package com.tfcr.tfcrfixes;

import java.util.Map;
import java.util.WeakHashMap;
import net.dries007.tfc.world.TFCChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.trygve55.eratosthenes.MapProjectionHolder;

/** Only the Nether and End use local limits. Eratosthenes owns Overworld wrap. */
public final class TravelSafety {
    private TravelSafety() {}
    private static final Map<ServerPlayer, Footing> LAST = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> MESSAGES = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> RETRY = new WeakHashMap<>();
    private record Footing(boolean nether, BlockPos feet, int tick) {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(TravelSafety::tick);
    }

    public static void notice(ServerPlayer player, String key) {
        if (player.tickCount - MESSAGES.getOrDefault(player, -200) < 120) return;
        MESSAGES.put(player, player.tickCount);
        player.displayClientMessage(Component.translatable("tfcr.travel." + key), true);
    }

    /** Test the actual map projection, including its equator offset, without loading any chunks. */
    public static boolean outsideMap(ServerLevel target, double x, double z) {
        if (target.dimension() != Level.OVERWORLD ||
                !(target.getChunkSource().getGenerator() instanceof TFCChunkGenerator)) return false;
        try {
            var map = MapProjectionHolder.get();
            if (Math.abs(z - map.getEquatorOffset()) >= map.getHalfMeridian()) return true;
            int half = map.getHalfCircumferenceAtLatitude(map.getLatitude(new Vec3(0, 0, z)));
            return half > 0 && Math.abs(x) > half;
        } catch (IllegalStateException notReady) {
            // A world without a projection keeps its normal portal handling.
            return false;
        }
    }

    private static void tick(ServerTickEvent.Post event) {
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            ServerLevel level = p.serverLevel();
            boolean nether = level.dimension() == Level.NETHER;
            if (!nether && level.dimension() != Level.END) {
                LAST.remove(p);
                RETRY.remove(p);
                continue;
            }
            if (!p.isAlive() || p.isSpectator()) continue;
            int zLimit = nether ? 2500 : 5000;
            double gap = Math.min(5000 - Math.abs(p.getX()), zLimit - Math.abs(p.getZ()));
            if (gap > 48) {
                LAST.remove(p);
                continue;
            }
            if (gap > 0) {
                RETRY.remove(p);
                if (gap >= 4 && gap <= 30 && p.onGround() && !p.isPassenger() && p.tickCount % 3 == 0
                        && safe(level, p.blockPosition())) {
                    LAST.put(p, new Footing(nether, p.blockPosition().immutable(), p.tickCount));
                }
                continue;
            }
            if (p.tickCount < RETRY.getOrDefault(p, -1)) continue;
            RETRY.put(p, p.tickCount + 20);
            // Do not eject riders or pull a player off a flying craft.
            if (p.isPassenger() || p.isFallFlying() || p.getAbilities().flying) {
                notice(p, "turn");
                continue;
            }
            BlockPos here = p.blockPosition();
            var last = LAST.get(p);
            BlockPos target = last != null && last.nether() == nether && p.tickCount - last.tick() < 200
                    && last.feet().distSqr(here) <= 1024 && safe(level, last.feet()) ? last.feet() : null;
            if (target == null && gap >= -16) target = nearby(level, here, zLimit);
            if (target == null) {
                notice(p, "turn");
                continue;
            }
            p.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
            p.setDeltaMovement(Vec3.ZERO);
            p.fallDistance = 0;
            p.hurtMarked = true;
            LAST.remove(p);
            notice(p, "edge");
        }
    }

    private static BlockPos nearby(ServerLevel level, BlockPos pos, int zLimit) {
        int x = Math.clamp(pos.getX(), -4994, 4993);
        int z = Math.clamp(pos.getZ(), -zLimit + 6, zLimit - 7);
        for (int r = 0; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                for (int dy = 0; dy <= 4; dy++) {
                    int y = pos.getY() + (dy % 2 == 0 ? -dy / 2 : (dy + 1) / 2);
                    var feet = new BlockPos(x + dx, y, z + dz);
                    if (safe(level, feet)) return feet;
                }
            }
        }
        return null;
    }

    // A solid floor and an open cross around the feet. Check again at the moment of transfer.
    private static boolean safe(ServerLevel level, BlockPos feet) {
        if (!level.getWorldBorder().isWithinBounds(feet) || feet.getY() <= level.getMinBuildHeight()
                || feet.getY() + 2 >= level.getMaxBuildHeight()) return false;
        for (Direction d : Direction.values()) {
            if (d == Direction.UP) continue;
            var at = d == Direction.DOWN ? feet : feet.relative(d);
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4);
            if (chunk == null) return false;
            var floor = chunk.getBlockState(at.below());
            if (!chunk.getBlockState(at).isAir() || !chunk.getBlockState(at.above()).isAir()
                    || !floor.getFluidState().isEmpty() || !floor.isFaceSturdy(chunk, at.below(), Direction.UP)
                    || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)
                    || floor.is(Blocks.CACTUS) || floor.is(Blocks.POWDER_SNOW)) return false;
        }
        return true;
    }
}
