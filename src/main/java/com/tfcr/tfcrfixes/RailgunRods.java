package com.tfcr.tfcrfixes;

import blusunrize.immersiveengineering.api.tool.RailgunHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/** Wrought iron is valid for this tool without making it vanilla iron in every recipe. */
final class RailgunRods {
    private RailgunRods() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(RailgunRods::onTags);
    }

    private static synchronized void onTags(TagsUpdatedEvent event) {
        var registry = BuiltInRegistries.ITEM;
        var iron = registry.getOptional(ResourceLocation.parse("immersiveengineering:stick_iron"));
        var rod = registry.getOptional(ResourceLocation.parse("tfc:metal/rod/wrought_iron"));
        if (iron.isEmpty() || rod.isEmpty()) return;

        var projectile = RailgunHandler.getProjectile(iron.get().getDefaultInstance());
        if (projectile != null && RailgunHandler.getProjectile(rod.get().getDefaultInstance()) == null) {
            var ingredient = Ingredient.of(rod.get());
            RailgunHandler.registerProjectile(() -> ingredient, projectile);
        }
    }
}
