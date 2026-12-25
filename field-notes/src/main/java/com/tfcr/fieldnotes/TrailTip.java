package com.tfcr.fieldnotes;

import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ids and bit positions are persistent. Append new topics without reassigning old ones. */
enum TrailTip {
    COLD(0, 3, "tfc:wool_cloth", 0x5B2FCE4917369975L),
    HEAT(1, 3, "cold_sweat:waterskin", 0x5B2FCE4917369975L),
    THIRST(2, 3, "tfc:ceramic/jug", 0x4621165AE02945E7L),
    RAIN(3, 2, "tfc:straw", 0x6FD979AE52D97E48L),
    WATER(4, 2, "tfc:wooden_bucket", 0x4621165AE02945E7L),
    STONE(5, 1, "tfc:rock/loose/granite", 0x52E9D69037FA9CC6L),
    ANIMAL(6, 1, "tfc:small_raw_hide", 0x72AAB4000A000001L),
    PLANT(7, 1, "tfc:food/blueberry", 0x72AAB60003000001L),
    MEAL(8, 1, "tfcr_fixes:travel_lunch", 0x72AAB60002000001L),
    FIRE(9, 1, "tfc:firestarter", 0x31DC9CC3F6C92B9AL),
    MINING(10, 2, "tfc:wood/support/oak", 0x5D6BE2A315BFBD2AL),
    PAIL(11, 1, "tfc:wooden_bucket", 0x1D8D0D09087A335FL),
    MAIL(12, 1, "firmapost:letter", 0x72AAB4000B000002L),
    FLIGHT(13, 1, "aeronautics:andesite_propeller", 0x68B1EFDD124CFF4FL),
    ANGLING(14, 1, "handson_tfc_fishing:rod", 0x72AAB40007000001L);

    final int bit, priority;
    final String icon, key;
    final long quest;
    private ItemStack badge;

    TrailTip(int slot, int priority, String icon, long quest) {
        this.bit = 1 << slot;
        this.priority = priority;
        this.icon = icon;
        this.quest = quest;
        this.key = name().toLowerCase(Locale.ROOT);
    }

    ItemStack badge() {
        if (badge == null) {
            var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(icon)).orElse(Items.BOOK);
            badge = new ItemStack(item);
        }
        return badge;
    }

    static Component text(String name, Object... args) {
        return Component.translatable("tip.tfcr_field_notes." + name, args);
    }
    Component title() { return text(key + ".title"); }
    Component description() {
        return text(key + ".body", NotebookClient.KEY.getTranslatedKeyMessage());
    }
    int accent() {
        return switch (priority) {
            case 3 -> 0xFFFFAD72;
            case 2 -> 0xFF91CFF0;
            default -> 0xFF86DBB1;
        };
    }
}
