package com.tfcr.fieldnotes;

import net.minecraft.world.entity.Mob;
import untamedwilds.entity.ComplexMob;

/** Loaded only for an actual Untamed Wilds entity. */
final class WildVariants {
    private WildVariants() {}

    static int read(Mob mob) {
        if (mob instanceof ComplexMob animal && animal.getVariant() >= 0 && animal.getVariant() < 99)
            return animal.getVariant();
        return -1;
    }

    static void preview(Mob mob, int variant) {
        if (mob instanceof ComplexMob animal && variant >= 0 && variant < 99) animal.setVariant(variant);
    }
}
