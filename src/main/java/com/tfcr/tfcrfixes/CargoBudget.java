package com.tfcr.tfcrfixes;

import java.util.ArrayDeque;
import net.dries007.tfc.common.component.food.FoodComponent;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Admission checks only. Never edit an existing stack, block extraction or change packet limits. */
public final class CargoBudget {
    private static final TagKey<Item> SINGLE = tag("tfcr:no_parcel_nesting");
    private static final TagKey<Item> PARCEL = tag("create:packages");
    private static final TagKey<Item> DRAWER = tag("functionalstorage:drawer_storage_denylist");
    private static final int COST = 64 * 1024, MAX_DEPTH = 24, MAX_NODES = 2048;
    private CargoBudget() {}
    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }

    public static boolean blockedInDrawer(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(DRAWER) || oversized(stack));
    }

    public static boolean blockedInParcel(ItemStack stack) {
        // Create forwards an existing parcel unchanged. Do not break forwarding routes.
        return !stack.isEmpty() && (stack.is(SINGLE) || oversized(stack));
    }

    public static boolean blockedInLetter(ItemStack stack) {
        return stack.is(PARCEL) || blockedInParcel(stack);
    }

    // Keep simple ingredient transfers cheap. Unknown modded components are
    // measured too, even when an item has no vanilla container component.
    private static boolean bounded(DataComponentPatch patch) {
        for (var entry : patch.entrySet()) {
            var key = entry.getKey();
            if (entry.getValue().isEmpty() || key.isTransient()) continue;
            if (key == DataComponents.DAMAGE || key == DataComponents.MAX_DAMAGE
                || key == DataComponents.MAX_STACK_SIZE || key == DataComponents.REPAIR_COST
                || key == DataComponents.RARITY || key == DataComponents.CUSTOM_MODEL_DATA
                || key == DataComponents.MAP_ID) continue;
            if (entry.getValue().get() instanceof FoodComponent food && food.getTraits().size() <= 16) continue;
            if (HEAT.equals(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(key))) continue;
            return false;
        }
        return true;
    }

    private static final ResourceLocation HEAT = ResourceLocation.fromNamespaceAndPath("tfc", "heat");

    public static boolean oversized(ItemStack stack) {
        if (stack.isEmpty()) return false;
        var patch = stack.getComponentsPatch();
        if (patch.isEmpty() || bounded(patch)) return false;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return false; // Client preview. The server decides.
        try {
            return overLimit(stack.save(server.registryAccess()));
        } catch (RuntimeException | StackOverflowError invalid) {
            return true;
        }
    }

    // NBT's in-memory cost includes compound keys and primitive arrays. This is
    // deliberately a budget for storage, not a claim about compressed wire sizes.
    public static boolean overLimit(Tag root) {
        record Node(Tag value, int depth) {}
        var pending = new ArrayDeque<Node>();
        pending.push(new Node(root, 1));
        int seen = 0;
        long cost = 0;
        while (!pending.isEmpty()) {
            var next = pending.pop();
            if (++seen > MAX_NODES || next.depth() > MAX_DEPTH) return true;
            if (next.value() instanceof CompoundTag compound) {
                if (compound.size() > MAX_NODES - pending.size()) return true;
                cost += 48;
                for (var key : compound.getAllKeys()) {
                    cost += 64 + 2L * key.length();
                    pending.push(new Node(compound.get(key), next.depth()+1));
                }
            } else if (next.value() instanceof ListTag list) {
                if (list.size() > MAX_NODES - pending.size()) return true;
                cost += 37 + 4L * list.size();
                for (var entry : list) pending.push(new Node(entry, next.depth()+1));
            } else {
                cost += Integer.toUnsignedLong(next.value().sizeInBytes());
            }
            if (cost > COST) return true;
        }
        return false;
    }
}
