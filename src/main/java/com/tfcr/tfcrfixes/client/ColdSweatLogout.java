package com.tfcr.tfcrfixes.client;

import com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager;
import com.momosoftworks.coldsweat.common.capability.temperature.ITemperatureCap;
import com.momosoftworks.coldsweat.core.init.ModDataAttachments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Release Cold Sweat 2.4.5 references at the end of a client session or single-player world. */
public final class ColdSweatLogout {
    public static void register() {
        var addon = ModList.get().getModContainerById("cold_sweat");
        if (addon.isEmpty() || !"2.4.5".equals(addon.get().getModInfo().getVersion().toString())) return;
        // Temperature samplers use a DummyEntity that never leaves the level normally.
        // A LAN guest disconnecting must not flush the host's running server.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerStoppedEvent.class, event -> {
            if (!event.getServer().isDedicatedServer()) EntityTempManager.CAP_CACHE.clearServer();
        });
        if (Boolean.getBoolean("tfcr.stockTemperatureEffects")) return;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClientPlayerNetworkEvent.LoggingOut.class, event -> {
            var player = event.getPlayer();
            if (player == null) return;
            // Reuse Cold Sweat's own unregister + clear operation on the departing client only.
            // Never create an attachment, touch temperature values, or visit server players.
            player.getExistingData(ModDataAttachments.ENTITY_TEMPERATURE).ifPresent(ITemperatureCap::clearTempEffects);
        });
    }

    private ColdSweatLogout() {}
}
