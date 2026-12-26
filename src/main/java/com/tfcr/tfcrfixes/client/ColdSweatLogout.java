package com.tfcr.tfcrfixes.client;

import com.momosoftworks.coldsweat.common.capability.temperature.ITemperatureCap;
import com.momosoftworks.coldsweat.core.init.ModDataAttachments;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

/** A disconnected local player may miss EntityLeaveLevelEvent on the client. */
public final class ColdSweatLogout {
    public static void register() {
        if (Boolean.getBoolean("tfcr.stockTemperatureEffects")) return;
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ClientPlayerNetworkEvent.LoggingOut.class, event -> {
            var player = event.getPlayer();
            if (player == null) return;
            var addon = ModList.get().getModContainerById("cold_sweat");
            if (addon.isEmpty() || !"2.4.5".equals(addon.get().getModInfo().getVersion().toString())) return;
            // Reuse Cold Sweat's own unregister + clear operation on the departing client only.
            // Never create an attachment, touch temperature values, or visit server players.
            player.getExistingData(ModDataAttachments.ENTITY_TEMPERATURE).ifPresent(ITemperatureCap::clearTempEffects);
        });
    }

    private ColdSweatLogout() {}
}
