package com.tfcr.tfcrfixes;

import java.util.Map;
import java.util.Set;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.blockentities.AnvilBlockEntity;
import net.dries007.tfc.common.blockentities.AnvilBlockEntity.WeldStatus;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.recipes.HeatingRecipe;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Repairs only run after TFC declined to weld this exact pair. The item being
 * mended stays in its original slot. Neither the preview nor a client click
 * consumes anything, rolls a die, or sends a user-selected result to the server.
 */
public final class AnvilRepairs {
    private AnvilRepairs() {}

    private static final ResourceLocation FIRST_REPAIR =
            ResourceLocation.fromNamespaceAndPath("tfcr_fixes", "forge/first_repair");

    private record Metal(int tier, TagKey<Item> ingots, TagKey<Item> rods, TagKey<Item> nuggets) {
        private Metal(int tier, String name) {
            this(tier, common("ingots/" + name), common("rods/" + name),
                common("nuggets/" + ("wrought_iron".equals(name) ? "iron" : name)));
        }
        private static TagKey<Item> common(String path) {
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
        }
        Filler accepts(ItemStack material) {
            if (material.is(ingots)) return Filler.INGOT;
            if (material.is(rods)) return Filler.ROD;
            if (material.is(nuggets)) return Filler.NUGGET;
            return null;
        }
    }

    // Same tiers as the pack's double-ingot welds.
    private static final Map<String, Metal> METALS = Map.of(
        "copper", new Metal(0, "copper"),
        "bronze", new Metal(1, "bronze"),
        "black_bronze", new Metal(1, "black_bronze"),
        "bismuth_bronze", new Metal(1, "bismuth_bronze"),
        "wrought_iron", new Metal(2, "wrought_iron"),
        "steel", new Metal(3, "steel"),
        "black_steel", new Metal(4, "black_steel"),
        "red_steel", new Metal(5, "red_steel"),
        "blue_steel", new Metal(5, "blue_steel")
    );
    private static final Set<String> EQUIPMENT = Set.of("pickaxe", "propick", "axe", "shovel",
        "hoe", "hammer", "chisel", "saw", "scythe", "javelin", "knife", "mace", "sword",
        "shears", "fishing_rod", "shield", "helmet", "chestplate", "greaves", "boots",
        "horse_armor", "tuyere");
    private static final TagKey<Item> INGOTS = Metal.common("ingots");
    private static final TagKey<Item> RODS = Metal.common("rods");
    private static final TagKey<Item> NUGGETS = Metal.common("nuggets");

    private enum Filler {
        INGOT(100, 5), ROD(50, 7), NUGGET(10, 9);
        final int amount, risk;
        Filler(int amount, int risk) {
            this.amount = amount;
            this.risk = risk;
        }
    }

    private static Metal identify(ItemStack gear) {
        if (!gear.isDamageableItem() || gear.getCount() != 1) return null;
        var id = BuiltInRegistries.ITEM.getKey(gear.getItem());
        var path = id.getPath();
        if (id.getNamespace().equals("tfcbutchery")) {
            for (String start : new String[]{"skinning_knife_", "butcher_knife_"}) {
                if (path.startsWith(start)) return METALS.get(path.substring(start.length()));
            }
            return null;
        }
        if (!path.startsWith("metal/")) return null;
        int cut = path.indexOf('/', 6);
        if (cut < 0) return null;
        String part = path.substring(6, cut);
        boolean allowed = switch (id.getNamespace()) {
            case "tfc" -> EQUIPMENT.contains(part);
            case "rnr" -> part.equals("mattock");
            case "tfcscraping" -> part.equals("scraping_knife");
            case "tfcsuperhammer" -> part.equals("superhammer") || part.equals("supershovel");
            case "precisionprospecting" -> part.equals("prospector_hammer")
                    || part.equals("mineral_prospector") || part.equals("prospector_drill");
            default -> false;
        };
        return allowed ? METALS.get(path.substring(cut + 1)) : null;
    }

    public record Plan(int slot, WeldStatus status, String problem, int normal, int poor, int risk) {
        private Plan(int slot, WeldStatus status, String problem) {
            this(slot, status, problem, 0, 0, 0);
        }
        public Component hint() {
            if (problem != null) return message(problem);
            if (risk == 0) return message("exact", normal);
            return message("preview", normal, risk, poor);
        }
    }

    private static boolean hot(ItemStack stack) {
        var heat = HeatCapability.view(stack);
        return heat != null && heat.canWeld();
    }

    public static Plan inspect(AnvilBlockEntity anvil) {
        var inv = anvil.getInventory();
        ItemStack left = inv.getMain(), right = inv.getSecondary();
        if (left.isEmpty() || right.isEmpty()) return null;
        int slot = left.isDamageableItem() ? 0 : 1;
        ItemStack gear = slot == 0 ? left : right, filler = slot == 0 ? right : left;
        Metal metal = identify(gear);
        if (metal == null || filler.getCount() != 1 || filler.isDamageableItem()
                || filler.has(DataComponents.CONTAINER) || filler.has(DataComponents.BUNDLE_CONTENTS)) return null;
        Filler kind = metal.accepts(filler);
        if (kind == null) {
            if (!filler.is(INGOTS) && !filler.is(RODS) && !filler.is(NUGGETS)) return null;
            return new Plan(slot, WeldStatus.PROBLEM_INGOTS, "wrong");
        }
        if (!gear.isDamaged()) return new Plan(slot, WeldStatus.PROBLEM_INGOTS, "full");
        if (anvil.getTier() < metal.tier) return new Plan(slot, WeldStatus.PROBLEM_TIER, "tier");
        // Use the undamaged return, not the remaining metal in a worn item.
        // A worn wrought-iron item returns cast iron, but takes wrought iron to repair.
        var recipe = HeatingRecipe.getRecipe(gear);
        if (recipe == null) return null;
        int cost = recipe.getDisplayOutputFluid().getAmount();
        if (cost < 100 || gear.getMaxDamage() <= 0) return null;
        int yield = (int) ((long) gear.getMaxDamage() * kind.amount / cost);
        if (yield <= 0) return new Plan(slot, WeldStatus.PROBLEM_INGOTS, "small");
        if (!hot(filler) && !hot(gear)) {
            return new Plan(slot, WeldStatus.PROBLEM_HEAT, kind == Filler.NUGGET ? "chip_heat" : "heat");
        }
        if (!inv.getStackInSlot(3).is(TFCTags.Items.WELDING_FLUX)) {
            return new Plan(slot, WeldStatus.PROBLEM_FLUX, "flux");
        }
        int missing = gear.getDamageValue();
        int reduced = Math.max(1, yield / 2);
        return new Plan(slot, WeldStatus.WELDABLE, null, Math.min(missing, yield),
                Math.min(missing, reduced), missing <= reduced ? 0 : kind.risk);
    }

    public static Component message(String key, Object... args) {
        return Component.translatable("tfcr_fixes.weld." + key, args);
    }

    public static boolean hasHammer(AnvilBlockEntity anvil, Player player) {
        var hammers = TFCTags.Items.TOOLS_HAMMER;
        return anvil.getInventory().getStackInSlot(2).is(hammers)
                || (player != null && (player.getMainHandItem().is(hammers)
                || player.getOffhandItem().is(hammers)));
    }

    public static InteractionResult apply(AnvilBlockEntity anvil, Player player) {
        Level level = anvil.getLevel();
        if (level == null || anvil.isRemoved() || player == null || player.level() != level) {
            return InteractionResult.PASS;
        }
        var plan = inspect(anvil);
        if (plan == null) return InteractionResult.PASS;
        var inv = anvil.getInventory();
        if (plan.problem != null) return fail(player, plan.problem);
        if (!hasHammer(anvil, player)) return fail(player, "hammer");
        if (level.isClientSide) return InteractionResult.SUCCESS;

        boolean lost = plan.normal != plan.poor && level.random.nextInt(100) < plan.risk;
        int gain = lost ? plan.poor : plan.normal;
        ItemStack fixed = inv.getStackInSlot(plan.slot).copy();
        fixed.setDamageValue(fixed.getDamageValue() - gain);
        var heat = HeatCapability.get(fixed);
        if (heat != null) {
            var hotStock = HeatCapability.get(inv.getStackInSlot(1 - plan.slot));
            if (hotStock != null) heat.setTemperatureIfWarmer(hotStock);
        }
        inv.setStackInSlot(1 - plan.slot, ItemStack.EMPTY);
        inv.setStackInSlot(3, inv.getStackInSlot(3).copyWithCount(inv.getStackInSlot(3).getCount() - 1));
        inv.setStackInSlot(plan.slot, fixed);
        anvil.markForSync();
        // The server awards the criterion only after the gear and both inputs
        // have been updated. A normal weld or a preview never counts as a repair.
        if (player instanceof ServerPlayer smith) {
            var entry = smith.server.getAdvancements().get(FIRST_REPAIR);
            if (entry != null) smith.getAdvancements().award(entry, "restored");
        }
        player.displayClientMessage(message(lost ? "loss" : "done", gain), true);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult fail(Player player, String key) {
        if (!player.level().isClientSide) player.displayClientMessage(message(key), true);
        return InteractionResult.FAIL;
    }
}
