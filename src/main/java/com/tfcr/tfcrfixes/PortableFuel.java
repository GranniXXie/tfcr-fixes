package com.tfcr.tfcrfixes;

import com.xenrao.portableengineliquidfuel.PortableEngineLiquidFuelMod;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;

/** PELF's server-synced values describe one bucket. A superheated entry wins. */
public record PortableFuel(int ticks, boolean superheated) {
    public static PortableFuel forFluid(Fluid fluid) {
        if (fluid == null || !ModList.get().isLoaded("portable_engine_liquid_fuel")) return null;
        var holder = fluid.builtInRegistryHolder();
        var data = holder.getData(PortableEngineLiquidFuelMod.SUPER_ENGINE_FUEL);
        boolean hot = data != null;
        if (!hot) data = holder.getData(PortableEngineLiquidFuelMod.ENGINE_FUEL);
        // Simulated 1.3.3 interprets this threshold as infinite fuel.
        if (data == null || data.burnTime() <= 0 || data.burnTime() >= 51_840_000) return null;
        return new PortableFuel(data.burnTime(), hot);
    }
}
