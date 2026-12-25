package com.tfcr.tfcrfixes;

import java.util.ArrayList;
import java.util.List;
import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Four individual portions. Only normal player inventory slots support packing/unpacking.
 * There is no capability, extra screen, automatic transfer or ticking per player. */
public final class TravelLunch extends Item {
    static final int PORTIONS = 4;
    static final int SLOTS = 36;
    static final String BOX_ID = "tfcr_fixes:travel_lunch";
    static final String CONTENTS_ID = "tfcr_fixes:portions";
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
        DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, TFCRFixes.MODID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> MEALS =
        COMPONENTS.register("portions", () -> DataComponentType.<ItemContainerContents>builder()
            .persistent(ItemContainerContents.CODEC)
            .networkSynchronized(ItemContainerContents.STREAM_CODEC).build());
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TFCRFixes.MODID);
    public static final DeferredItem<TravelLunch> BOX = ITEMS.register("travel_lunch", TravelLunch::new);

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        ITEMS.register(bus);
        NeoForge.EVENT_BUS.addListener(TravelLunch::indicator);
    }

    private TravelLunch() {
        super(new Properties().stacksTo(1));
    }

    static ItemContainerContents contents(ItemStack stack) {
        return stack.getOrDefault(MEALS.get(), ItemContainerContents.EMPTY);
    }

    static boolean eligible(ItemStack stack) {
        if (stack.isEmpty() || stack.is(BOX) || !stack.getItem().canFitInsideContainerItems()
            || stack.has(DataComponents.CONTAINER) || stack.has(DataComponents.BUNDLE_CONTENTS)) return false;
        var food = FoodCapability.get(stack);
        if (food == null || food.getCreationDate() < 0 || food.isRotten()) return false;
        var stats = food.getData();
        return (stats.hunger() > 0 || stats.saturation() > 0) && Float.isFinite(food.getDecayDateModifier());
    }

    static int firstBox(Player player) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack box = player.getInventory().getItem(i);
            if (box.getCount() != 1 || !box.is(BOX)) continue;
            var packed = contents(box);
            if (packed.getSlots() > PORTIONS) continue;
            for (var one : packed.nonEmptyItems()) {
                if (one.getCount() == 1 && eligible(one)) return i;
            }
        }
        return -1;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack box, ItemStack cursor, Slot slot, ClickAction click,
                                           Player player, SlotAccess access) {
        if (click != ClickAction.SECONDARY || box.getCount() != 1) return false;
        if (slot.container != player.getInventory() || slot.getContainerSlot() < 0
            || slot.getContainerSlot() >= SLOTS || slot.isFake() || !slot.allowModification(player)
            || slot.getItem() != box) return false;
        var current = contents(box);
        if (current.getSlots() > PORTIONS) return true;
        var portions = new ArrayList<ItemStack>(PORTIONS);
        current.nonEmptyItemsCopy().forEach(portions::add);
        if (cursor.isEmpty()) {
            if (portions.isEmpty()) return false;
            if (!access.set(portions.removeFirst())) return true;
        } else {
            if (portions.size() == PORTIONS || !eligible(cursor)) {
                if (!player.level().isClientSide) player.displayClientMessage(Component.translatable(
                    portions.size() == PORTIONS ? "tfcr.lunch.full" : "tfcr.lunch.invalid"), true);
                return true;
            }
            portions.add(cursor.copyWithCount(1));
            var candidate = box.copy();
            candidate.set(MEALS.get(), ItemContainerContents.fromItems(portions));
            if (CargoBudget.oversized(candidate)) {
                if (!player.level().isClientSide)
                    player.displayClientMessage(Component.translatable("tfcr.lunch.invalid"), true);
                return true;
            }
            cursor.shrink(1);
        }
        if (portions.isEmpty()) box.remove(MEALS.get());
        else box.set(MEALS.get(), ItemContainerContents.fromItems(portions));
        slot.setChanged();
        return true;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return contents(stack).getSlots() > 0; }
    @Override public int getBarWidth(ItemStack stack) { return Math.min(13, (13 * contents(stack).getSlots() + 2) / PORTIONS); }
    @Override public int getBarColor(ItemStack stack) { return 0x65CE9D; }

    @Override
    public void appendHoverText(ItemStack box, TooltipContext context, List<Component> text, TooltipFlag flag) {
        var packed = contents(box);
        text.add(Component.translatable("tfcr.lunch.use", packed.getSlots()).withStyle(ChatFormatting.GOLD));
        for (var item : packed.nonEmptyItems()) {
            boolean rotten = FoodCapability.isRotten(item);
            text.add(Component.literal("  ").append(rotten
                ? Component.translatable("tfcr.lunch.spoiled", item.getHoverName()) : item.getHoverName())
                .withStyle(rotten ? ChatFormatting.RED : ChatFormatting.GRAY));
        }
        text.add(Component.translatable("tfcr.lunch.offline").withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable("tfcr.lunch.order").withStyle(ChatFormatting.GRAY));
    }

    private static void indicator(ItemTooltipEvent event) {
        var player = event.getEntity();
        var stack = event.getItemStack();
        if (player == null || !(stack.getItem() instanceof TravelLunch) || contents(stack).getSlots() == 0) return;
        int first = firstBox(player);
        boolean active = first >= 0 && player.getInventory().getItem(first) == stack;
        event.getToolTip().add(Component.translatable(active ? "tfcr.lunch.ready" : "tfcr.lunch.wait")
            .withStyle(active ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
    }
}
