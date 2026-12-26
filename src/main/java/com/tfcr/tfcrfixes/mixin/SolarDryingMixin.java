package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.DryingMatBlockEntity;
import com.eerussianguy.firmalife.common.blockentities.SimpleItemRecipeBlockEntity;
import com.eerussianguy.firmalife.common.blocks.SolarDrierBlock;
import com.eerussianguy.firmalife.common.recipes.DryingRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tfcr.tfcrfixes.SolarDrying;
import java.util.function.Supplier;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DryingMatBlockEntity.class, remap = false)
abstract class SolarDryingMixin extends SimpleItemRecipeBlockEntity<DryingRecipe> implements SolarDrying {
    @Unique private static final String tfcr$KEY = "tfcr_solar_remaining";
    @Unique private int tfcr$remaining;

    private SolarDryingMixin(BlockEntityType<?> type, BlockPos pos, BlockState state,
                             String name, Supplier<Integer> ticks) {
        super(type, pos, state, name, ticks);
    }

    @Override public boolean tfcr$pausedForRain() { return tfcr$remaining > 0; }

    // These methods are inherited, not declared on Firmalife 3.0.16's drying mat.
    @Override public long getTicksLeft() {
        return tfcr$pausedForRain() ? tfcr$remaining : super.getTicksLeft();
    }

    @Override public void resetCounter() {
        tfcr$remaining = 0;
        super.resetCounter();
    }

    @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        if (tfcr$pausedForRain()) tag.putInt(tfcr$KEY, tfcr$remaining);
    }

    @Override public void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        if (getBlockState().getBlock() instanceof SolarDrierBlock) {
            tfcr$remaining = Math.clamp(tag.getInt(tfcr$KEY), 0, getDuration());
        }
        if (level != null && level.isClientSide) cachedRecipe = null;
    }

    // First game-time check is after recipe lookup and before either rain or completion.
    @Inject(method = "serverTick", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/level/Level;getGameTime()J"), require = 1)
    private static void tfcr$updateLid(Level level, BlockPos pos, BlockState state,
                                       DryingMatBlockEntity mat, CallbackInfo ci) {
        if (state.getBlock() instanceof SolarDrierBlock && mat.getCachedRecipe() != null) {
            ((SolarDryingMixin) (Object) mat).tfcr$weather(level.isRainingAt(pos.above()));
        }
    }

    @Unique private void tfcr$weather(boolean wet) {
        if (wet == tfcr$pausedForRain()) return;
        if (wet) {
            tfcr$remaining = Math.clamp(super.getTicksLeft(), 0, getDuration());
            if (tfcr$remaining == 0) return;
        } else {
            startTick = Calendars.SERVER.getTicks() - (getDuration() - tfcr$remaining);
            tfcr$remaining = 0;
        }
        setChanged();
        markForSync();
    }

    @WrapOperation(method = "serverTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;isRainingAt(Lnet/minecraft/core/BlockPos;)Z"), require = 1)
    private static boolean tfcr$openMat(Level world, BlockPos pos, Operation<Boolean> check,
                                       Level level, BlockPos here, BlockState state) {
        return !(state.getBlock() instanceof SolarDrierBlock) && check.call(world, pos);
    }
}
