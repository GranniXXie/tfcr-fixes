package com.tfcr.tfcrfixes.mixin;

import com.aeronauticaldiesel.content.EngineCutoff;
import com.xenrao.portableengineliquidfuel.ILavaTankProvider;
import com.xenrao.portableengineliquidfuel.PortableEngineLiquidFuelMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.portable_engine.PortableEngineBlockEntity",
        remap = false)
public abstract class PortableEngineFuelMixin {
    @Shadow public abstract int getCurrentBurnTime();
    @Shadow public abstract void setCurrentBurnTime(int ticks);
    @Shadow public abstract void setSuperHeated(boolean superHeated);

    // After Simulated's normal countdown / solid fuel and AD's HEAD cutoff, but
    // before PELF 2.0.0's order-1000 TAIL callback. Never skip the engine tick.
    @Inject(method = "tick()V", at = @At("TAIL"), order = 900, cancellable = true, remap = false)
    private void tfcr_fixes$settleLiquidFuel(CallbackInfo ci) {
        BlockEntity engine = (BlockEntity) (Object) this;
        var level = engine.getLevel();
        if (level == null || level.isClientSide || !ModList.get().isLoaded("portable_engine_liquid_fuel")
                || !(engine instanceof ILavaTankProvider provider)) {
            return;
        }
        var tank = provider.crb_getLavaTank();
        if (tank.getFluidAmount() < 1000) {
            return;
        }
        // AD parks burn time and sets the live counter to zero. That is NOT an
        // invitation for the other tank to feed a stopped engine every tick.
        var pos = engine.getBlockPos();
        if (getCurrentBurnTime() > 0 || (ModList.get().isLoaded("aeronautical_diesel")
                && (engine.getPersistentData().contains("AeronauticalDieselPausedBurn")
                    || EngineCutoff.isActive(level, pos)))) {
            ci.cancel(); // keep the reserve; bypass the reflective TAIL consumer
            return;
        }
        var fluid = tank.getFluid().getFluid().builtInRegistryHolder();
        var fuel = fluid.getData(PortableEngineLiquidFuelMod.SUPER_ENGINE_FUEL);
        boolean superHeated = fuel != null;
        if (!superHeated) {
            fuel = fluid.getData(PortableEngineLiquidFuelMod.ENGINE_FUEL);
        }
        if (fuel == null) {
            return;
        }
        int ticks = fuel.burnTime();
        if (ticks <= 0 || ticks >= 51_840_000 || tank.drain(1000, FluidAction.SIMULATE).getAmount() != 1000) {
            ci.cancel(); // Simulated 1.3.3 treats this threshold as infinite fuel
            return;
        }
        if (tank.drain(1000, FluidAction.EXECUTE).getAmount() == 1000) {
            setCurrentBurnTime(ticks);
            setSuperHeated(superHeated);
            engine.setChanged();
            var state = engine.getBlockState();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }
}
