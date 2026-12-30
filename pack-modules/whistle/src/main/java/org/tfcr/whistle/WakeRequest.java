package org.tfcr.whistle;

import java.util.Comparator;
import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.dries007.tfc.common.entities.livestock.horse.TFCHorse;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** One outstanding lookup per caller. IO completion never touches the world. */
final class WakeRequest {
    private static final int TIMEOUT = 100;
    private static final TicketType<UUID> LOOKUP = TicketType.create(
        "tfcr_whistle", Comparator.<UUID>naturalOrder(), TIMEOUT + 1);
    private final ServerLevel level;
    private final UUID caller;
    private final InteractionHand hand;
    private final ItemStack item;
    private final UUID horseId;
    private final ChunkPos chunk;
    private final CompletableFuture<Boolean> exists;
    private int remaining = TIMEOUT;
    private boolean ticket;

    WakeRequest(ServerPlayer player, InteractionHand hand, UUID horseId, ChunkPos chunk) {
        this.level = player.serverLevel();
        this.caller = player.getUUID();
        this.hand = hand;
        this.item = player.getItemInHand(hand);
        this.horseId = horseId;
        this.chunk = chunk;
        CollectFields status = new CollectFields(new FieldSelector(StringTag.TYPE, "Status"));
        exists = level.getChunkSource().chunkMap.chunkScanner().scanChunk(chunk, status)
            .handle((ignored, error) -> error == null && status.getResult() instanceof CompoundTag tag
                && "minecraft:full".equals(tag.getString("Status")));
    }

    static void tick(ServerTickEvent.Post event) {
        WhistleData data = WhistleData.get(event.getServer());
        Iterator<WakeRequest> iterator = data.requests.values().iterator();
        while (iterator.hasNext()) {
            WakeRequest request = iterator.next();
            boolean finished = true;
            try {
                finished = request.poll(data);
            } finally {
                if (finished) {
                    request.release();
                    iterator.remove();
                }
            }
        }
    }

    static void stop(ServerStoppingEvent event) {
        WhistleData data = WhistleData.get(event.getServer());
        data.requests.values().forEach(WakeRequest::release);
        data.requests.clear();
    }

    static void cancel(ServerPlayer player) {
        WakeRequest request = WhistleData.get(player.server).requests.remove(player.getUUID());
        if (request != null) request.release();
    }

    private boolean poll(WhistleData data) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(caller);
        if (player == null || player.serverLevel() != level || !BoneWhistle.canCall(player)
                || player.getItemInHand(hand) != item || !horseId.equals(BoneWhistle.horseId(player, item))) return true;
        WhistleData.Location location = data.find(horseId);
        if (--remaining <= 0 || location == null || !location.dimension().equals(level.dimension().location().toString())
                || location.chunk() != chunk.toLong()) {
            BoneWhistle.tell(player, "missing");
            return true;
        }
        if (BoneWhistle.cooling(player, data)) return true;
        if (!ticket) {
            if (!exists.isDone()) return false;
            if (!exists.getNow(false) || !level.getWorldBorder().isWithinBounds(chunk)) {
                BoneWhistle.tell(player, "missing");
                return true;
            }
            // Radius 0 gives FULL visibility at the recorded chunk without ticking distant entities.
            level.getChunkSource().addRegionTicket(LOOKUP, chunk, 0, caller);
            ticket = true;
            return false;
        }
        if (!level.areEntitiesLoaded(chunk.toLong())) return false;
        Entity target = level.getEntity(horseId);
        if (target == null) return false;
        if (target instanceof TFCHorse horse && horse.chunkPosition().equals(chunk)) {
            BoneWhistle.call(player, horse, data);
        } else {
            BoneWhistle.tell(player, "missing");
        }
        return true;
    }

    private void release() {
        if (ticket) level.getChunkSource().removeRegionTicket(LOOKUP, chunk, 0, caller);
    }
}
