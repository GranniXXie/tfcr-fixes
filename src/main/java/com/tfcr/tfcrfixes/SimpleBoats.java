package com.tfcr.tfcrfixes;

import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Retire the plank-only boats when the shipbuilding addon is present. Never delete saved entities. */
public final class SimpleBoats {
    private static final boolean ENABLED = ModList.get().isLoaded("firmacivport");
    private SimpleBoats() {}
    public static boolean retired(ResourceLocation id) {
        if (!ENABLED) return false;
        String path = id.getPath();
        return switch (id.getNamespace()) {
            case "minecraft" -> path.endsWith("_boat") || path.endsWith("_raft");
            case "tfc", "afc", "beneath" -> path.startsWith("wood/boat/");
            default -> false;
        };
    }
    static void register(IEventBus bus) {
        if (!ENABLED) return;
        NeoForge.EVENT_BUS.addListener(SimpleBoats::use);
        bus.addListener(SimpleBoats::dispensers);
    }
    private static void use(PlayerInteractEvent.RightClickItem event) {
        if (retired(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()))) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }
    private static void dispensers(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var dropOnly = new DefaultDispenseItemBehavior();
            BuiltInRegistries.ITEM.entrySet().forEach(entry -> {
                if (retired(entry.getKey().location())) DispenserBlock.registerBehavior(entry.getValue(), dropOnly);
            });
        });
    }
}
