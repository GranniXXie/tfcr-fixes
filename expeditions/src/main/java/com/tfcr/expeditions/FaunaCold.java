package com.tfcr.expeditions;

import com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import java.util.Map;
import java.util.WeakHashMap;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import static com.tfcr.expeditions.FaunaExposure.*;

/** Species-specific cold stress in the last quarter of the two-year scenario. */
@EventBusSubscriber(modid = Expeditions.ID)
public final class FaunaCold {
    private static final String CHILL = "tfcr_expeditions.chill";
    private static final String HARNESS = "aeronautics_harness:link";
    private static final TagKey<EntityType<?>> EXEMPT = tag("exempt");
    private static final TagKey<EntityType<?>> WARM = tag("warm");
    private static final TagKey<EntityType<?>> MILD = tag("mild");
    private static final TagKey<EntityType<?>> TEMPERATE = tag("temperate");
    private static final TagKey<EntityType<?>> HARDY = tag("hardy");
    private static final Map<ServerPlayer, Long> WARNED = new WeakHashMap<>();
    private static final boolean SABLE = ModList.get().isLoaded("sable");

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Expeditions.id("fauna/" + name));
    }

    // A pack can grant protection or a hardier tier without replacing the other tags.
    static int limit(EntityType<?> type) {
        if (type.is(EXEMPT)) return UNAFFECTED;
        if (type.is(HARDY)) return -45;
        if (type.is(TEMPERATE)) return -30;
        if (type.is(MILD)) return -15;
        if (type.is(WARM)) return -5;
        return UNAFFECTED;
    }

    private static boolean active(ServerLevel level, int day) {
        return level.dimension() == Level.OVERWORLD && IceAge.exodus(level.getServer())
            && IceAge.elapsed() >= day * WinterClock.DAY;
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || (mob.tickCount + mob.getId()) % SAMPLE_TICKS != 0
                || !(mob.level() instanceof ServerLevel level) || level.players().isEmpty()) return;
        sample(mob, level);
    }

    static void sample(Mob mob, ServerLevel level) {
        if (!active(level, 270) || !mob.isAlive()) return;
        int limit = limit(mob.getType());
        if (limit == UNAFFECTED) return;
        var data = mob.getPersistentData();
        if (mob.hasCustomName() || mob.isInvulnerable() || mob.isNoAi() || mob.isPassenger() || mob.isVehicle()
                || mob instanceof TamableAnimal pet && pet.isTame()
                || mob instanceof AbstractHorse horse && (horse.isTamed() || horse.getOwnerUUID() != null)
                || data.contains(HARNESS) || SABLE && Deck.tracking(mob)
                || EntityTempManager.isTemperatureEnabled(mob) || !mob.canFreeze() || mob.getTicksFrozen() > 0) {
            data.remove(CHILL);
            return;
        }
        var feet = mob.blockPosition();
        if (!loaded(level, feet, 5)) return;
        float temperature = Climate.get(level).getInstantTemperature(level, feet);
        boolean cold = temperature < limit;
        // Open pasture never needs the camp inspection. Roof and hearth matter, walls are optional.
        if (cold && level.getHeight(Heightmap.Types.MOTION_BLOCKING, feet.getX(), feet.getZ()) > feet.getY() + 2) {
            int room = Camp.inspect(level, feet);
            cold = exposed(temperature, limit, (room & Camp.ROOF) != 0, (room & Camp.FIRE) != 0);
        }
        int before = data.getInt(CHILL);
        if (before == 0 && !cold) return;
        int count = next(before, cold);
        if (count == 0) data.remove(CHILL);
        else data.putInt(CHILL, count);
        if (!cold) return;
        if (count % WARNING == 0) warn(level, mob);
        if (count == FIRST_HIT) mob.hurt(mob.damageSources().freeze(), mob.getMaxHealth() * .1f);
    }

    private static void warn(ServerLevel level, Mob mob) {
        long time = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player instanceof FakePlayer || player.distanceToSqr(mob) > 24 * 24) continue;
            Long last = WARNED.get(player);
            if (last != null && time - last < 2400) continue;
            WARNED.put(player, time);
            player.displayClientMessage(Expeditions.text("fauna.cold", mob.getType().getDescription()), true);
        }
        level.sendParticles(ParticleTypes.SNOWFLAKE, mob.getX(), mob.getY() + mob.getBbHeight() + .2,
            mob.getZ(), 3, .2, .1, .2, .01);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void spawn(MobSpawnEvent.SpawnPlacementCheck event) {
        // Never look up a live world or calendar from a WorldGenRegion or a worker thread.
        if (!(event.getLevel() instanceof ServerLevel level) || !level.getServer().isSameThread()
                || (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.CHUNK_GENERATION)
                || !event.getPlacementCheckResult() || !active(level, 324)) return;
        int limit = limit(event.getEntityType());
        if (limit != UNAFFECTED && loaded(level, event.getPos(), 0)
                && Climate.get(level).getInstantTemperature(level, event.getPos()) < limit) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    private static boolean loaded(ServerLevel level, BlockPos pos, int radius) {
        var source = level.getChunkSource();
        for (int x = (pos.getX() - radius) >> 4; x <= (pos.getX() + radius) >> 4; ++x)
            for (int z = (pos.getZ() - radius) >> 4; z <= (pos.getZ() + radius) >> 4; ++z)
                if (source.getChunkNow(x, z) == null) return false;
        return true;
    }

    private static final class Deck {
        static boolean tracking(Mob mob) {
            return mob instanceof EntityMovementExtension movement && movement.sable$getTrackingSubLevel() != null;
        }
    }

    private FaunaCold() {}
}
