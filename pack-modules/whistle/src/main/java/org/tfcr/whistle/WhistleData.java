package org.tfcr.whistle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.dries007.tfc.common.entities.livestock.horse.TFCHorse;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/** Per-save index. Never contains an entity snapshot or authority to ride a horse. */
final class WhistleData extends SavedData {
    record Location(String dimension, long chunk) {}
    private static final Factory<WhistleData> FACTORY = new Factory<>(WhistleData::new, WhistleData::read);
    private final Map<UUID, Location> lastSeen = new HashMap<>();
    private final Map<UUID, Long> cooldown = new HashMap<>();
    final Map<UUID, WakeRequest> requests = new HashMap<>();

    static WhistleData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "tfcr_whistle");
    }

    Location find(UUID id) {
        return lastSeen.get(id);
    }

    void mark(TFCHorse horse) {
        Location pos = new Location(horse.level().dimension().location().toString(), horse.chunkPosition().toLong());
        if (!pos.equals(lastSeen.put(horse.getUUID(), pos))) setDirty();
    }

    long remaining(UUID player, long now) {
        long end = cooldown.getOrDefault(player, 0L);
        if (end != 0 && end <= now) {
            cooldown.remove(player);
            setDirty();
        }
        return Math.max(0L, end - now);
    }

    void startCooldown(UUID player, long now) {
        cooldown.put(player, now + 6000);
        setDirty();
    }

    static void join(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel world && event.getEntity() instanceof TFCHorse horse) {
            WhistleData data = get(world.getServer());
            if (data.lastSeen.containsKey(horse.getUUID())) data.mark(horse);
        }
    }

    static void move(EntityEvent.EnteringSection event) {
        if (event.didChunkChange() && event.getEntity() instanceof TFCHorse horse
                && horse.level() instanceof ServerLevel world && !horse.isRemoved()) {
            WhistleData data = get(world.getServer());
            if (data.lastSeen.containsKey(horse.getUUID())) data.mark(horse);
        }
    }

    static void leave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel world) || !(event.getEntity() instanceof TFCHorse horse)) return;
        WhistleData data = get(world.getServer());
        if (!data.lastSeen.containsKey(horse.getUUID())) return;
        Entity.RemovalReason reason = horse.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) {
            data.lastSeen.remove(horse.getUUID());
            data.setDirty();
        } else if (reason == null || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
            data.mark(horse);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag positions = new ListTag();
        lastSeen.forEach((id, pos) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Horse", id);
            entry.putString("Dimension", pos.dimension());
            entry.putLong("Chunk", pos.chunk());
            positions.add(entry);
        });
        tag.put("Locations", positions);
        ListTag players = new ListTag();
        cooldown.forEach((id, until) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", id);
            entry.putLong("Until", until);
            players.add(entry);
        });
        tag.put("Cooldowns", players);
        return tag;
    }

    private static WhistleData read(CompoundTag tag, HolderLookup.Provider registries) {
        WhistleData data = new WhistleData();
        for (Tag value : tag.getList("Locations", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) value;
            if (entry.hasUUID("Horse") && entry.contains("Chunk", Tag.TAG_LONG)) {
                data.lastSeen.put(entry.getUUID("Horse"), new Location(entry.getString("Dimension"), entry.getLong("Chunk")));
            }
        }
        for (Tag value : tag.getList("Cooldowns", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) value;
            if (entry.hasUUID("Player")) data.cooldown.put(entry.getUUID("Player"), entry.getLong("Until"));
        }
        return data;
    }
}
