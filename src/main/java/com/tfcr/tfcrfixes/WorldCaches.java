package com.tfcr.tfcrfixes;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import com.tfcr.tfcrfixes.mixin.ComponentCacheAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import com.tfcr.tfcrfixes.mixin.EncoderEntries;
import com.tfcr.tfcrfixes.mixin.TradeCacheAccess;
import net.minecraft.core.HolderLookup;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Do not let an encoder key or a trade-list provider hold the previous save's map. */
final class WorldCaches {
    static void register() {
        if (Boolean.getBoolean("tfcr.stockWorldCaches")) return;
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (REGEN_PLAYER != null) REGEN_PLAYER.compareAndSet(e.getEntity(), (Player) null);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            if (REGEN_PLAYER != null && REGEN_PLAYER.get() instanceof Player p && p.getServer() == e.getServer()) {
                REGEN_PLAYER.compareAndSet(p, (Player) null);
            }
            release(e.getServer().registryAccess());
        });
        if (FMLEnvironment.dist == Dist.CLIENT) Client.register();
    }

    private static void release(HolderLookup.Provider owner) {
        // Entries are pure memoized encodings. RegistryOps in the strong key retain the LevelStem.
        var cache = ((EncoderEntries) ComponentCacheAccess.tfcr$encoderCache()).tfcr$entries();
        cache.invalidateAll();
        cache.cleanUp();
        if (owner != null && ModList.get().isLoaded("moonlight")) {
            // This value owns its registry and thus also the weak ChatType key. Invalidate only this side.
            TradeCacheAccess.tfcr$listings().invalidate(owner);
        }
    }

    private static final class Client {
        static void register() {
            NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
                    var player = e.getPlayer();
                    release(player == null ? null : player.registryAccess());
                });
        }
    }

    // Cold Sweat 2.4.5 stores the tick's player on FoodData. Only release that exact instance
    // when it leaves. A later player or a build without the injection must remain unaffected.
    private static final VarHandle REGEN_PLAYER = regenPlayer();

    private static VarHandle regenPlayer() {
        try {
            return MethodHandles.privateLookupIn(FoodData.class, MethodHandles.lookup())
                .findStaticVarHandle(FoodData.class, "STORED_PLAYER", Player.class);
        } catch (ReflectiveOperationException | SecurityException missing) {
            com.mojang.logging.LogUtils.getLogger().debug("FoodData has no accessible Cold Sweat player slot", missing);
            return null;
        }
    }

    private WorldCaches() {}
}
