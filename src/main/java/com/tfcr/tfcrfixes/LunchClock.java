package com.tfcr.tfcrfixes;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.dries007.tfc.util.calendar.Calendars;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Snapshot only the chosen slot in server-owned player data. A box in a chest or on
 * another player never carries a transferable pause. The game also saves players
 * periodically: each write replaces the checkpoint and only loading consumes it.
 */
public final class LunchClock {
    private static final String KEY = "tfcr_fixes:lunch_break";

    private LunchClock() {}

    public static void save(ServerPlayer player, CompoundTag data) {
        data.remove(KEY);
        if (!player.server.isDedicatedServer()) return;
        int slot = TravelLunch.firstBox(player);
        if (slot < 0) return;
        long clock = Calendars.SERVER.getTicks();
        var checkpoint = new CompoundTag();
        checkpoint.putInt("slot", slot);
        checkpoint.putLong("clock", clock);
        var meals = TravelLunch.contents(player.getInventory().getItem(slot));
        for (int i = 0; i < meals.getSlots(); i++) {
            ItemStack item = meals.getStackInSlot(i);
            if (item.getCount() != 1 || !TravelLunch.eligible(item)) continue;
            var food = FoodCapability.get(item);
            if (food == null || food.getRottenDate() <= clock) continue;
            checkpoint.putLong("date" + i, food.getCreationDate());
            checkpoint.putString("id" + i, BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
        }
        data.put(KEY, checkpoint);
    }

    /** Run before Inventory.load. TFC can permanently mark an old date rotten
     * during ItemStack construction. Only adjust an exact match, never round it. */
    public static void load(ServerPlayer player, CompoundTag data) {
        if (!player.server.isDedicatedServer() || !data.contains(KEY, Tag.TAG_COMPOUND)) return;
        var checkpoint = data.getCompound(KEY);
        data.remove(KEY);
        if (!checkpoint.contains("slot", Tag.TAG_INT) || !checkpoint.contains("clock", Tag.TAG_LONG)) return;
        int slot = checkpoint.getInt("slot");
        long start = checkpoint.getLong("clock"), now = Calendars.SERVER.getTicks();
        if (slot < 0 || slot >= TravelLunch.SLOTS || start < 0 || now <= start) return;
        long elapsed = now - start;
        for (var entry : data.getList("Inventory", Tag.TAG_COMPOUND)) {
            var box = (CompoundTag) entry;
            if (!box.contains("Slot", Tag.TAG_BYTE) || box.getByte("Slot") != slot) continue;
            if (!TravelLunch.BOX_ID.equals(box.getString("id")) || !one(box)) return;
            var packed = box.getCompound("components").getList(TravelLunch.CONTENTS_ID, Tag.TAG_COMPOUND);
            if (packed.size() > TravelLunch.PORTIONS) return;
            for (int i = 0; i < packed.size(); i++) {
                var portion = packed.getCompound(i);
                var food = portion.getCompound("item");
                if (!checkpoint.contains("date" + i, Tag.TAG_LONG) || !portion.contains("slot", Tag.TAG_INT)
                    || portion.getInt("slot") != i || !one(food)
                    || !food.getString("id").equals(checkpoint.getString("id" + i))) continue;
                var raw = food.getCompound("components").getCompound("tfc:food");
                long date = checkpoint.getLong("date" + i);
                if (date >= 0 && date <= Long.MAX_VALUE - elapsed && raw.contains("creation_date", Tag.TAG_LONG)
                    && date == raw.getLong("creation_date")) {
                    raw.putLong("creation_date", date + elapsed);
                }
            }
            return;
        }
    }

    private static boolean one(CompoundTag stack) {
        return !stack.contains("count") || stack.getInt("count") == 1;
    }
}
