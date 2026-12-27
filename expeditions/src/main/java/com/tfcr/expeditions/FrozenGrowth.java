package com.tfcr.expeditions;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

@EventBusSubscriber(modid = Expeditions.ID)
public final class FrozenGrowth {
    private FrozenGrowth() {}

    // Covers vanilla crops, industrial hemp, Farmer's Delight and rich soil.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGrow(CropGrowEvent.Pre event) {
        if (IceAge.sealed(event.getLevel())) event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }

    // Cancel before vanilla applies growth or consumes the item, including dispensers.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBonemeal(BonemealEvent event) {
        if (IceAge.sealed(event.getLevel())) event.setCanceled(true);
    }
}
