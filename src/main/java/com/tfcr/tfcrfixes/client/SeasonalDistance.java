package com.tfcr.tfcrfixes.client;

import com.mojang.logging.LogUtils;
import com.teamtea.eclipticseasons_voxycompact.compat.CompatModule.CommonConfig;
import com.teamtea.eclipticseasons_voxycompact.compat.voxy.client.VoxyGeometryRefreshManager;
import com.teamtea.eclipticseasons_voxycompact.compat.voxy.client.VoxyTintManager;
import java.lang.ref.WeakReference;
import java.util.function.IntSupplier;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** ESTFC samples TFC time, while VoxyCompact normally waits for a solar term.
 * Coalesce jumps in the TFC calendar and thaw/frost crossings. Do not refresh
 * a whole world on each weather packet, chunk load, or rendering frame.
 */
public final class SeasonalDistance {
    private static volatile IntSupplier winterStage = () -> 0;
    private WeakReference<ClientLevel> world = new WeakReference<>(null);
    private long day;
    private long month;
    private int climate;
    private int cooldown;
    private int pending;
    private int attempts;
    private int ticks;
    private boolean disabled;
    private int stage;
    private boolean geometry, recolour;

    private SeasonalDistance() {}

    /** Optional client hook. The supplier must not retain a player or world. */
    public static void bindWinterStage(IntSupplier supplier) {
        winterStage = supplier;
    }

    public static void register() {
        if (!Boolean.getBoolean("tfcr.disableSeasonalRefresh")) {
            NeoForge.EVENT_BUS.addListener(new SeasonalDistance()::tick);
        }
    }

    private void tick(ClientTickEvent.Post event) {
        if (disabled || ++ticks % 20 != 0) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD || mc.player == null) {
            world.clear();
            return;
        }
        if (mc.isPaused() || !level.hasChunkAt(mc.player.blockPosition())) return;
        try {
            if (!CommonConfig.voxyCompatibility.get() || !CommonConfig.voxyAutoRefresh.get()) return;
            long current = Math.floorDiv(Calendars.CLIENT.getCalendarTicks(), 24000L);
            long season = Math.floorDiv(current, Math.max(1, Calendars.CLIENT.getCalendarDaysInMonth()));
            boolean fresh = world.get() != level;
            if (fresh || current != day) {
                var pos = mc.player.blockPosition();
                float c = Climate.get(level).getInstantTemperature(level, pos);
                int band = c < -4 ? -1 : c > 0 ? 1 : 0;
                if (fresh) {
                    world = new WeakReference<>(level);
                    pending = cooldown = attempts = stage = 0;
                    geometry = recolour = false;
                } else if (season != month || Math.abs(current - day) > 1 || day > current || band != climate) {
                    pending = 5;
                    attempts = 0;
                    geometry = true;
                }
                day = current;
                month = season;
                climate = band;
            }
            // Roxy resamples its own variants. Compact's snow and native leaf
            // models use a separate biome table. A thaw also needs this pass.
            int next = winterStage.getAsInt();
            if (next != stage) {
                geometry |= Math.max(stage, next) >= 3;
                recolour = true;
                stage = next;
                pending = 5;
                attempts = 0;
            }
            if (cooldown > 0) --cooldown;
            if (pending == 0 || --pending > 0) return;
            if (cooldown != 0) {
                pending = cooldown;
                return;
            }
            if (recolour) {
                recolour = false;
                RoxyWinterRefresh.request(level);
            }
            if (geometry && CommonConfig.voxyRefreshSeasonalModels.get() && !VoxyGeometryRefreshManager.refreshAll()) {
                if (++attempts < 6) pending = 3;
                return;
            }
            if (CommonConfig.voxyRefreshOnSolarTermChange.get()) VoxyTintManager.refreshAll();
            geometry = false;
            cooldown = 30;
            LogUtils.getLogger().debug("Refreshed distant seasons for TFC day {}", day);
        } catch (RuntimeException | LinkageError unsupported) {
            disabled = true;
            LogUtils.getLogger().warn("Seasonal refresh unavailable, retaining upstream scheduling", unsupported);
        }
    }
}
