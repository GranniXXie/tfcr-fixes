package com.tfcr.tfcrfixes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** The IE hammer can rotate just one of a tavern barrel's 27 parts, breaking its tap connection. */
final class TavernBarrelGuard {
    private static final ResourceLocation HAMMER = ResourceLocation.parse("immersiveengineering:hammer");
    private static final ResourceLocation BARREL = ResourceLocation.parse("kaleidoscope_tavern:barrel");

    private TavernBarrelGuard() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(TavernBarrelGuard::protect);
    }

    private static void protect(PlayerInteractEvent.RightClickBlock event) {
        if (!HAMMER.equals(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()))) return;
        var state = event.getLevel().getBlockState(event.getPos());
        if (!BARREL.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
        if (event.getLevel().isClientSide()) {
            event.getEntity().displayClientMessage(Component.translatable("tfcr.tavern.cannot_rotate"), true);
        }
    }
}
