package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.momosoftworks.coldsweat.util.entity.DummyEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create Cold Sweat 1.1.2 prunes the proxy's fans by distance. A removed fan can
 * share the replacement's position and still contribute its angular term at zero RPM.
 * The target has just looked up and accepted the current block entity in this level.
 */
@Pseudo
@Mixin(targets = "net.orion.create_cold_sweat.blockeffects.EncasedFan", remap = false)
public abstract class DeckFanReplacementMixin {
    @WrapOperation(method = "getTemperature(Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/BlockPos;D)D", at = @At(value = "INVOKE",
            target = "Ljava/util/Set;add(Ljava/lang/Object;)Z"), require = 1, allow = 1)
    private boolean tfcr$forgetReplacedDeckFan(Set<?> fans, Object value, Operation<Boolean> original,
            Level level, LivingEntity subject, BlockState state, BlockPos pos, double distance) {
        boolean added = original.call(fans, value);
        if (!added || fans.size() < 2 || !(level instanceof ServerLevel server)
                || server.dimension() != Level.OVERWORLD || !server.getServer().isSameThread()
                || !(subject instanceof DummyEntity) || subject.level() != level
                || !(value instanceof BlockEntity current) || current.isRemoved()
                || current.getLevel() != level || !current.getBlockPos().equals(pos)
                || !ModList.get().isLoaded("sable")) return added;
        if (!(Sable.HELPER.getContaining(server, pos) instanceof ServerSubLevel ship)
                || ship.isRemoved() || ship.getLevel() != server) return added;

        for (var it = fans.iterator(); it.hasNext();) {
            Object entry = it.next();
            if (entry != current && entry instanceof BlockEntity old && old.isRemoved()
                    && old.getClass() == current.getClass() && old.getLevel() == level
                    && old.getBlockPos().equals(pos)) {
                it.remove();
            }
        }
        return added;
    }
}
