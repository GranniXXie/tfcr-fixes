package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tfcr.expeditions.IceAge;
import net.dries007.tfc.common.blockentities.ThermometerBlockEntity;
import net.dries007.tfc.util.climate.Climate;
import net.dries007.tfc.util.tooltip.BlockEntityTooltips;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** TFC 4.2.16's ambient thermometer tooltip normally samples the player instead of the instrument. */
@Mixin(value = BlockEntityTooltips.class, remap = false)
public abstract class GlacialThermometerMixin {
    @ModifyExpressionValue(method = "lambda$static$5(Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/entity/BlockEntity;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target =
                    "Lnet/dries007/tfc/client/ClimateRenderCache;getInstantTemperature()F"),
            require = 0, allow = 1)
    private static float tfcr$thermometerAt(float cached, Level level, BlockState state, BlockPos pos, BlockEntity be) {
        if (!(level instanceof ClientLevel client) || level.dimension() != Level.OVERWORLD
                || !IceAge.storyVisible() || !(be instanceof ThermometerBlockEntity)
                || be.getLevel() != level || be.isRemoved() || !be.getBlockPos().equals(pos)) return cached;
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread() || mc.level != level || mc.player == null || mc.player.level() != level) return cached;
        // Sable storage coordinates can be remote. Do not sample them as local terrain.
        if (!mc.player.getEyePosition().closerThan(Vec3.atCenterOf(pos), mc.player.blockInteractionRange() + 1)) return cached;
        int x = pos.getX() >> 4, z = pos.getZ() >> 4;
        var chunk = client.getChunkSource().getChunkNow(x, z);
        if (chunk == null || chunk instanceof EmptyLevelChunk || chunk.getLevel() != level
                || chunk.getPos().x != x || chunk.getPos().z != z) return cached;
        var status = ChunkData.get(chunk).status();
        if (status != ChunkData.Status.CLIENT && status != ChunkData.Status.FULL) return cached;
        return Climate.get(client).getInstantTemperature(client, pos);
    }
}
