package com.tfcr.tfcrfixes;

import com.momosoftworks.coldsweat.api.temperature.block_temp.BlockTemp;
import com.momosoftworks.coldsweat.api.temperature.modifier.SublevelBlockTempModifier;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.util.entity.DummyEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Collection;
import net.atobaazul.tfc_coldsweat.temperature.block.CharcoalForgeBlockTemp;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** Isolated compatibility experiment. A scan can claim only cells it visited for this player. */
public final class DeckThermal {
    public static final String CALCULATE = "calculate(Lnet/minecraft/world/entity/LivingEntity;"
            + "Lcom/momosoftworks/coldsweat/api/util/Temperature$Trait;)Ljava/util/function/Function;";
    public static final String FAN_CALL = "getTemperature(Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/core/BlockPos;D)D";
    public static final String SOURCE_CALL =
            "Lcom/momosoftworks/coldsweat/api/temperature/block_temp/BlockTemp;" + FAN_CALL;
    private static final String FAN_TEMP = "net.orion.create_cold_sweat.blockeffects.EncasedFan";
    private static final ResourceLocation FAN = ResourceLocation.parse("create:encased_fan");
    private static final ResourceLocation FORGE = ResourceLocation.parse("tfc:charcoal_forge");
    private static final ThreadLocal<Scan> CURRENT_FAN = new ThreadLocal<>();

    private DeckThermal() {}

    /** Implemented only on Cold Sweat's sublevel modifier, which is owned by the actor. */
    public interface Context {
        Scan tfcr$activeDeckScan();
        Receipt tfcr$lastDeckScan();
    }

    /** Per-modifier evidence for one tick. No reference to a world, entity or block entity escapes. */
    public static final class Receipt {
        private final int playerId, shipId;
        private final long tick;
        private final LongOpenHashSet forges = new LongOpenHashSet();
        private final LongOpenHashSet fans = new LongOpenHashSet();

        private Receipt(ServerPlayer player, ServerSubLevel ship) {
            playerId = player.getId();
            shipId = ship.getRuntimeId();
            tick = player.level().getGameTime();
        }
    }

    public static Scan start(LivingEntity subject, Temperature.Trait trait) {
        if (trait != Temperature.Trait.WORLD || !(subject instanceof ServerPlayer player)
                || !eligible(player) || !ModList.get().isLoaded("sable")
                || !ModList.get().isLoaded("coldsweat_altitude")) return null;
        return new Scan(player);
    }

    private static boolean eligible(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return !player.isRemoved() && player.isAlive() && !player.isSpectator()
                && level.dimension() == Level.OVERWORLD && level.getServer().isSameThread()
                && level.getServer().overworld() == level;
    }

    /** Mutable state exists only for the synchronous native sublevel calculation. */
    public static final class Scan {
        private final ServerPlayer player;
        private boolean resolved;
        private ServerSubLevel ship;
        private Vec3 feet;
        private LivingEntity subject;
        private long cell;
        private boolean fan;
        private Receipt receipt;

        private Scan(ServerPlayer player) {
            this.player = player;
        }

        private void resolve() {
            resolved = true;
            var level = player.serverLevel();
            var near = Sable.HELPER.getAllIntersecting(level, new BoundingBox3d(player.getBoundingBox().inflate(0.1)));
            ServerSubLevel candidate = null;
            for (var body : near) {
                if (!(body instanceof ServerSubLevel current) || current.isRemoved() || current.getLevel() != level
                        || candidate != null) return;
                candidate = current;
            }
            if (candidate == null) return;
            var tracking = Sable.HELPER.getTrackingOrVehicleSubLevel(player);
            if (tracking != null && tracking != candidate) return;
            var local = candidate.logicalPose().transformPositionInverse(player.position());
            if (!Double.isFinite(local.x) || !Double.isFinite(local.y) || !Double.isFinite(local.z)) return;
            var p = BlockPos.containing(local);
            var bounds = candidate.getPlot().getBoundingBox();
            if (bounds == null || !bounds.contains(p.getX(), p.getY(), p.getZ())) return;
            ship = candidate;
            feet = local;
        }

        /**
         * The native ray and fade share one point for every source on this cell. Decline a cell
         * with any extra provider except the three inert generic providers in this pack.
         */
        public Vec3 point(LivingEntity proxy, BlockState state, Collection<BlockTemp> sources, Vec3 center) {
            subject = null;
            if (!(proxy instanceof DummyEntity) || proxy.level() != player.level()) return null;
            var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            fan = FAN.equals(id);
            if (!fan && !FORGE.equals(id)) return null;
            int known = 0;
            for (BlockTemp source : sources) {
                if (fan ? isFan(source) : source.getClass() == CharcoalForgeBlockTemp.class) {
                    known++;
                    continue;
                }
                switch (source.getClass().getName()) {
                    case "net.atobaazul.tfc_coldsweat.temperature.block.IHeatableBlockTemp",
                         "net.atobaazul.tfc_coldsweat.temperature.block.compat.BottomOvenBlockTemp",
                         "net.atobaazul.tfc_coldsweat.temperature.block.compat.ApplianceBlockTemp" -> {}
                    default -> { return null; }
                }
            }
            if (known != (fan ? 2 : 1)) return null;
            if (!resolved) resolve();
            if (ship == null || ship.isRemoved()) return null;
            var pos = BlockPos.containing(center);
            if (Sable.HELPER.getContaining(player.serverLevel(), pos) != ship) return null;
            var localCenter = ship.logicalPose().transformPositionInverse(player.getBoundingBox().getCenter());
            if (proxy.position().distanceToSqr(localCenter) > 1.0e-8) return null;
            subject = proxy;
            cell = pos.asLong();
            var box = player.getBoundingBox().move(feet.subtract(player.position()));
            return new Vec3(Math.clamp(center.x, box.minX, box.maxX),
                    Math.clamp(center.y, box.minY, box.maxY),
                    Math.clamp(center.z, box.minZ, box.maxZ));
        }

        public boolean matches(BlockTemp source, Level level, LivingEntity proxy, BlockPos pos) {
            return subject == proxy && level == player.level() && pos.asLong() == cell
                    && (fan ? isFan(source) : source.getClass() == CharcoalForgeBlockTemp.class);
        }

        public boolean fan() { return fan; }
        public Receipt receipt() { return receipt; }

        public void note(double raw, double distance, BlockTemp source) {
            // A fan can legitimately contribute zero while its shared counter advances.
            if (!Double.isFinite(raw) || !(distance < source.range()) || (!fan && !(raw > 0))) return;
            if (receipt == null) receipt = new Receipt(player, ship);
            (fan ? receipt.fans : receipt.forges).add(cell);
        }

        public Scan enterFan() {
            Scan previous = CURRENT_FAN.get();
            CURRENT_FAN.set(this);
            return previous;
        }

        public void exitFan(Scan previous) {
            if (previous == null) CURRENT_FAN.remove();
            else CURRENT_FAN.set(previous);
        }
    }

    private static boolean isFan(BlockTemp source) {
        return FAN_TEMP.equals(source.getClass().getName());
    }

    public static Vec3 localFeet(LivingEntity proxy) {
        Scan scan = CURRENT_FAN.get();
        return scan != null && scan.subject == proxy ? scan.feet : null;
    }

    public static LivingEntity temperatureOwner(LivingEntity proxy) {
        Scan scan = CURRENT_FAN.get();
        return scan != null && scan.subject == proxy ? scan.player : proxy;
    }

    /** Called only on the separate Altitude scan and after that source ran normally. */
    public static boolean duplicate(BlockTemp source, Level level, LivingEntity actor, BlockPos pos) {
        if (!(actor instanceof ServerPlayer player) || player.level() != level || !eligible(player)) return false;
        boolean fan = isFan(source);
        if (!fan && source.getClass() != CharcoalForgeBlockTemp.class) return false;
        Receipt seen = null;
        for (var modifier : Temperature.getModifiers(player, Temperature.Trait.WORLD)) {
            if (!(modifier instanceof SublevelBlockTempModifier)) continue;
            if (seen != null || !(modifier instanceof Context context)) return false;
            seen = context.tfcr$lastDeckScan();
            if (seen == null || seen.tick != level.getGameTime() || seen.playerId != player.getId()) return false;
        }
        return seen != null && (fan ? seen.fans : seen.forges).contains(pos.asLong())
                && Sable.HELPER.getContaining(level, pos) instanceof ServerSubLevel ship
                && !ship.isRemoved() && ship.getLevel() == level && ship.getRuntimeId() == seen.shipId;
    }
}
