package com.tfcr.tfcrfixes.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The three Cosmonautics 26.12.310 separators derive support solely from the
 * facing and six link bits. Vanilla installs the new cache after its constructor
 * returns. A state with no previous cache computes support normally.
 */
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase$Cache", remap = false)
public abstract class SeparatorSupportMixin {
    @Unique private static volatile Boolean tfcr$separatorSupport;

    @Unique
    private static boolean tfcr$reuseSeparatorSupport() {
        Boolean enabled = tfcr$separatorSupport;
        if (enabled == null) {
            var mods = ModList.get();
            if (mods == null) return false;
            var mod = mods.getModContainerById("rocketnautics");
            if (mod.isEmpty()) return false;
            enabled = !Boolean.getBoolean("tfcr.stockSeparatorSupport")
                && "26.12.310".equals(mod.get().getModInfo().getVersion().toString());
            tfcr$separatorSupport = enabled;
        }
        return enabled;
    }

    @Redirect(method = "<init>(Lnet/minecraft/world/level/block/state/BlockState;)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/SupportType;isSupporting(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"),
        require = 0)
    private boolean tfcr$faceSupport(SupportType type, BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        if (level == EmptyBlockGetter.INSTANCE && pos == BlockPos.ZERO) {
            switch (state.getBlock().getClass().getName()) {
                case "dev.devce.rocketnautics.content.blocks.separator.SeparatorBlock",
                     "dev.devce.rocketnautics.content.blocks.separator.SeparatorChargeBlock",
                     "dev.devce.rocketnautics.content.blocks.separator.SeparatorShaftBlock" -> {
                    if (tfcr$reuseSeparatorSupport()) return state.isFaceSturdy(level, pos, face, type);
                }
            }
        }
        return type.isSupporting(state, level, pos, face);
    }
}
