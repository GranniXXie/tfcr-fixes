package com.tfcr.tfcrfixes.client;

import com.tfcr.tfcrfixes.TFCRFixes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = TFCRFixes.MODID, value = Dist.CLIENT)
public final class HullTooltip {
    private static final TagKey<Block> HULL = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(TFCRFixes.MODID, "impact_resistant"));

    @SubscribeEvent
    public static void hint(ItemTooltipEvent event) {
        if (event.getEntity() == null || !(event.getItemStack().getItem() instanceof BlockItem item)) return;
        if (item.getBlock().defaultBlockState().is(HULL) && Screen.hasShiftDown()
                && ModList.get().isLoaded("sablecollisiondamage")) {
            event.getToolTip().add(Component.translatable("tfcr_fixes.hull").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
