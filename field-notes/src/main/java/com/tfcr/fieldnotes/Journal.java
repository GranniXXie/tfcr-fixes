package com.tfcr.fieldnotes;

import java.util.Set;
import net.dries007.tfc.client.overworld.SolarCalculator;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** All positions, targets and dates are sampled by the server; the request only contains a browse flag. */
final class Journal {
    static final String BOOK = "tfcr_field_notes_v1";
    private static final Set<String> FAUNA = Set.of("tfc", "untamedwilds");
    private static final Set<String> FLORA = Set.of("tfc", "afc", "firmalife");
    static final int LIMIT = 768;
    private static final double REACH = 26;
    private static final double BOTANY = 6;
    private Journal() {}

    private record Subject(ResourceLocation type, BlockPos pos, int variant, String stage, boolean plant) {
        String key() { return (plant ? "p/" : "a/") + type + (variant == -1 ? "" : "/" + variant); }
    }

    private static boolean visibleAnimal(ServerPlayer player, Entity e) {
        if (!(e instanceof Mob mob) || !mob.isAlive() || mob.isInvisibleTo(player) || !mob.isPickable()
                || mob.isNoAi() || mob.getPersistentData().contains("lac_stage")) return false;
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        return FAUNA.contains(id.getNamespace()) && player.hasLineOfSight(mob);
    }

    private static Subject target(ServerPlayer player) {
        var level = player.serverLevel();
        if (player.isSpectator() || level.dimension() != Level.OVERWORLD) return null;
        var from = player.getEyePosition();
        var to = from.add(player.getViewVector(1).scale(REACH));
        // Keep the ray in already loaded chunks even for an observer near a view boundary.
        if (!level.hasChunksAt(BlockPos.containing(Math.min(from.x, to.x), Math.min(from.y, to.y), Math.min(from.z, to.z)),
                BlockPos.containing(Math.max(from.x, to.x), Math.max(from.y, to.y), Math.max(from.z, to.z)))) return null;
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        var end = hit.getLocation();
        var area = player.getBoundingBox().expandTowards(end.subtract(from)).inflate(1.0);
        var entity = ProjectileUtil.getEntityHitResult(player, from, end, area,
                e -> visibleAnimal(player, e), from.distanceToSqr(end));
        if (entity != null && entity.getEntity() instanceof Mob animal) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType());
            int variant = id.getNamespace().equals("untamedwilds") ? WildVariants.read(animal) : -1;
            return new Subject(id, animal.blockPosition(), variant, "", false);
        }
        if (hit.getType() != HitResult.Type.BLOCK || from.distanceToSqr(end) > BOTANY * BOTANY) return null;
        BlockPos pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String path = id.getPath();
        if (!FLORA.contains(id.getNamespace()) || !(path.startsWith("plant/") || path.startsWith("wild_crop/"))
                || path.startsWith("plant/potted/") || path.endsWith("_sapling") || path.endsWith("_branch")) return null;
        String stage = "";
        for (var entry : state.getValues().entrySet()) {
            if (entry.getKey().getName().equals("lifecycle")) stage = entry.getValue().toString().toLowerCase(java.util.Locale.ROOT);
        }
        return new Subject(id, pos, -1, stage, true);
    }

    static FieldNotes.Pages read(ServerPlayer player, boolean browse) {
        var root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag book = persisted.getCompound(BOOK);
        var subject = browse ? null : target(player);
        if (subject == null) return new FieldNotes.Pages(book.copy(), "", false);
        String key = subject.key();
        boolean fresh = !book.contains(key, Tag.TAG_COMPOUND);
        if (!record(player, subject, false, persisted, book)) return new FieldNotes.Pages(book.copy(), "", false);
        return new FieldNotes.Pages(book.copy(), key, fresh);
    }

    static void recordCatch(ServerPlayer player, ResourceLocation species) {
        var persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        record(player, new Subject(species, player.blockPosition(), -1, "", false),
                true, persisted, persisted.getCompound(BOOK));
    }

    private static boolean record(ServerPlayer player, Subject subject, boolean landed,
                                  CompoundTag persisted, CompoundTag book) {
        String key = subject.key();
        boolean fresh = !book.contains(key, Tag.TAG_COMPOUND);
        if (key.length() > 255 || (fresh && book.size() >= LIMIT)) return false;
        CompoundTag page = book.getCompound(key);
        var level = player.serverLevel();
        var pos = subject.pos();
        var calendar = Calendars.SERVER;
        var month = calendar.getHemispheralCalendarMonthOfYear(
                SolarCalculator.getInNorthernHemisphere(pos.getZ(), Climate.get(level).hemisphereScale()));
        int season = month.getSeason().ordinal();
        long day = calendar.getTotalCalendarDays();
        if (fresh) {
            page.putString("id", subject.type().toString());
            page.putBoolean("plant", subject.plant());
            page.putInt("variant", subject.variant());
            page.putLong("first", day);
        }
        if (fresh || page.getLong("last") != day) page.putInt("visits", page.getInt("visits") + 1);
        page.putLong("last", day);
        page.putLong("time", calendar.getCalendarTicks());
        page.putInt("season", season);
        page.putInt("seen", page.getInt("seen") | (1 << season));
        page.putInt("day", calendar.getCalendarDayOfMonth());
        page.putInt("month", calendar.getAbsoluteCalendarMonthOfYear().ordinal() + 1);
        page.putLong("year", calendar.getCalendarYear());
        page.putInt("height", pos.getY());
        page.putInt("temp", Math.round(Climate.getInstantTemperature(level, pos) * 10));
        page.putInt("rain", Math.round(Climate.getAverageRainfall(level, pos)));
        page.putString("stage", subject.stage());
        if (subject.stage().equals("flowering")) page.putInt("flowers", page.getInt("flowers") | (1 << season));
        if (subject.stage().equals("fruiting")) page.putInt("fruit", page.getInt("fruit") | (1 << season));
        if (landed) page.putInt("caught", page.getInt("caught") | (1 << season));
        book.put(key, page);
        persisted.put(BOOK, book);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return true;
    }
}
