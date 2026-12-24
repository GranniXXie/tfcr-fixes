package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dries007.tfc.common.blocks.ISlowEntities;
import net.dries007.tfc.util.Helpers;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Adjust only the tagged block's contribution, before TFC picks the slowest intersecting block. */
@Mixin(value = Helpers.class, remap = false)
public abstract class CaneSlowdownMixin {
    @Unique private static final TagKey<Block> tfcr$terrain = TagKey.create(Registries.BLOCK,
        ResourceLocation.fromNamespaceAndPath("tfccanes", "not_slowed_with_cane"));
    @Unique private static final TagKey<Item> tfcr$canes = TagKey.create(Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("tfcr_fixes", "walking_canes"));
    @Unique private static final TagKey<Item> tfcr$refined = TagKey.create(Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("tfcr_fixes", "refined_canes"));

    @WrapOperation(method = "slowEntityInsideBlocks", at = @At(value = "INVOKE",
        target = "Lnet/dries007/tfc/common/blocks/ISlowEntities;slowEntityFactor(Lnet/minecraft/world/level/block/state/BlockState;)F"))
    private static float tfcr$adjust(ISlowEntities block, BlockState state, Operation<Float> original, Entity entity) {
        float factor = original.call(block, state);
        if (factor >= 1 || !(entity instanceof Player player) || !state.is(tfcr$terrain)) return factor;
        if (player.isHolding(stack -> stack.is(tfcr$refined))) return 1.0F;
        return player.isHolding(stack -> stack.is(tfcr$canes)) ? 1.0F - (1.0F - factor) / 8.0F : factor;
    }
}
