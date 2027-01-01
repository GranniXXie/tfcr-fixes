package org.tfcr.whistle;

import net.dries007.tfc.common.entities.livestock.horse.TFCHorse;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public final class RecallGuard {
    private RecallGuard() {}

    private record Call(UUID owner, Path path) {
        boolean active(TFCHorse horse) {
            if (!(horse.level() instanceof ServerLevel world) || horse.isRemoved() || !horse.isAlive()
                    || horse.isVehicle() || horse.isPassenger() || horse.isLeashed() || horse.isNoAi()) return false;
            var player = world.getPlayerByUUID(owner);
            var nav = horse.getNavigation();
            // A panic, another AI goal or a rider may take over. Never restore a superseded path.
            return player != null && player.isAlive() && !player.isSpectator() && owner.equals(horse.getOwnerUUID())
                    && horse.distanceToSqr(player) > 9 && nav.getPath() == path && !nav.isDone() && !path.isDone();
        }
    }

    private static final Map<TFCHorse, Call> CALLS = new WeakHashMap<>();

    static void begin(ServerPlayer player, TFCHorse horse) {
        if (!player.server.isSameThread()) return;
        // Vanilla may reuse an equal path, so remember the one that navigation actually accepted.
        Path path = horse.getNavigation().getPath();
        if (path == null) return;
        var call = new Call(player.getUUID(), path);
        if (call.active(horse)) CALLS.put(horse, call);
    }

    static void expire(ServerTickEvent.Post event) {
        if (!CALLS.isEmpty()) CALLS.entrySet().removeIf(e -> !e.getValue().active(e.getKey()));
    }

    public static boolean blocks(TFCHorse horse) {
        if (!(horse.level() instanceof ServerLevel world) || !world.getServer().isSameThread()) return false;
        var call = CALLS.get(horse);
        if (call == null) return false;
        if (call.active(horse)) return true;
        CALLS.remove(horse);
        return false;
    }
}
