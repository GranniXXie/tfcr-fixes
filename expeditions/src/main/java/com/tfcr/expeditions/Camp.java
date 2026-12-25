package com.tfcr.expeditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** A compact windbreak around a lit hearth. Reads at most four chunks, never generates one. */
final class Camp {
    static final int ROOF = 1, WALLS = 2, FIRE = 4, READY = ROOF | WALLS | FIRE;
    private static final TagKey<Block> HEARTH = TagKey.create(Registries.BLOCK, Expeditions.id("hearths"));

    static int inspect(ServerLevel world, BlockPos feet) {
        var chunks = world.getChunkSource();
        for (int x = (feet.getX()-5) >> 4; x <= (feet.getX()+5) >> 4; x++)
            for (int z = (feet.getZ()-5) >> 4; z <= (feet.getZ()+5) >> 4; z++)
                if (chunks.getChunkNow(x,z) == null) return 0;
        int roofs = 0, walls = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (covered(world, feet.relative(d))) roofs++;
            for (int i = 1; i <= 4; i++) {
                BlockPos at = feet.relative(d,i);
                if (solid(world,at,d.getOpposite()) && solid(world,at.above(),d.getOpposite())) {
                    walls++;
                    break;
                }
            }
        }
        int result = roofs >= 3 && covered(world, feet) ? ROOF : 0;
        if (walls >= 3) result |= WALLS;
        if (fire(world, feet)) result |= FIRE;
        return result;
    }

    private static boolean covered(ServerLevel level, BlockPos pos) {
        for (int y = 2; y <= 5; y++) if (solid(level, pos.above(y), Direction.DOWN)) return true;
        return false;
    }

    private static boolean solid(ServerLevel level, BlockPos pos, Direction face) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock)
            return !state.getValue(BlockStateProperties.OPEN);
        return state.isFaceSturdy(level, pos, face);
    }

    static boolean lit(BlockState state) {
        return state.is(HEARTH) && state.hasProperty(BlockStateProperties.LIT)
            && state.getValue(BlockStateProperties.LIT);
    }

    private static boolean fire(ServerLevel level, BlockPos feet) {
        Vec3 eyes = Vec3.atCenterOf(feet.above());
        for (BlockPos at : BlockPos.betweenClosed(feet.offset(-3,-1,-3),feet.offset(3,1,3))) {
            if (at.distSqr(feet) > 10 || !lit(level.getBlockState(at))) continue;
            // A stove through a solid wall does not count.
            Vec3 to = Vec3.atCenterOf(at);
            boolean clear = true;
            for (int k = 1; k < 12; k++) {
                var sample = BlockPos.containing(eyes.lerp(to, k / 12.0));
                if (sample.equals(at)) break;
                if (level.getBlockState(sample).isCollisionShapeFullBlock(level, sample)) {
                    clear = false;
                    break;
                }
            }
            if (clear) return true;
        }
        return false;
    }

    private Camp() {}
}
