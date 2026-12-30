package com.tfcr.tfcrfixes.mixin;

import blusunrize.immersiveengineering.api.crafting.BottlingMachineRecipe;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockContext;
import blusunrize.immersiveengineering.api.multiblocks.blocks.util.MultiblockFace;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.bottling_machine.BottlingMachineLogic;
import blusunrize.immersiveengineering.common.register.IEItems;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** IE 12.4.2-194. Leave output, process ownership, serialization and dismantling to IE. */
@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.blocks.multiblocks.logic.bottling_machine.BottlingMachineLogic", remap = false)
public abstract class BottlingChestMixin {
    @Shadow @Final private static MultiblockFace OUTPUT_POS;

    @ModifyExpressionValue(
            method = "tickServer(Lblusunrize/immersiveengineering/api/multiblocks/blocks/env/IMultiblockContext;)V",
            at = @At(value = "INVOKE", target = "Lblusunrize/immersiveengineering/api/multiblocks/blocks/component/RedstoneControl$RSState;isEnabled(Lblusunrize/immersiveengineering/api/multiblocks/blocks/env/IMultiblockContext;)Z"),
            require = 1, allow = 1)
    private boolean tfcr$pauseAtFullChest(boolean enabled, IMultiblockContext<BottlingMachineLogic.State> ctx) {
        if (!enabled) return false;
        var state = ctx.getState();
        if (state.processor.getQueueSize() == 0) return true;

        var mb = ctx.getLevel();
        var level = mb.getRawLevel();
        var pos = mb.toAbsolute(OUTPUT_POS.posInMultiblock());
        if (!level.hasChunkAt(pos)) return true;
        var target = level.getBlockState(pos);
        var block = target.getBlock();
        boolean tfc = block instanceof net.dries007.tfc.common.blocks.wood.TFCChestBlock;
        if (!tfc && block != Blocks.CHEST && block != Blocks.TRAPPED_CHEST && block != Blocks.BARREL) return true;
        if (block != Blocks.BARREL && target.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                && !level.hasChunkAt(pos.relative(ChestBlock.getConnectedDirection(target)))) return true;
        var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, mb.toAbsolute(OUTPUT_POS.face()));
        if (handler == null) return true;
        int slots = handler.getSlots();
        if (tfc ? slots != 18 && slots != 36 : slots != 27 && slots != 54) return true;

        int empty = 0;
        boolean partial = false;
        for (int i = 0; i < slots; i++) {
            var there = handler.getStackInSlot(i);
            if (there.isEmpty()) {
                if (++empty >= 2) return true;
            } else if (there.getCount() < Math.min(there.getMaxStackSize(), handler.getSlotLimit(i))) {
                partial = true;
            }
        }
        if (empty == 1 || partial) {
            var recipe = state.processor.getQueue().get(0).getRecipe(level);
            if (recipe == null || recipe.getClass() != BottlingMachineRecipe.class) return true;
            var outputs = recipe.getItemOutputs();
            if (outputs.size() == 2 && outputs.get(0).is(IEItems.Misc.GRAPHITE_ELECTRODE.get())
                    && outputs.get(1).is(IEItems.Molds.MOLD_ROD.get())
                    && outputs.get(0).getCount() == 1 && outputs.get(1).getCount() == 1) {
                // IE inserts in slot order. The electrode can take the only empty slot
                // even when a partial stack later in the chest could have held it.
                int first = tfcr$availableSlot(handler, outputs.get(0), -1);
                if (first >= 0 && tfcr$availableSlot(handler, outputs.get(1), first) >= 0) return true;
            } else {
                if (empty == 1 || outputs.size() != 1 || outputs.get(0).isEmpty()) return true;
                if (ItemHandlerHelper.insertItem(handler, outputs.get(0).copy(), true).isEmpty()) return true;
            }
        }
        // The disabled branch still updates IE's energy averages. No manual FE or fluid debits.
        if (state.active) {
            state.active = false;
            ctx.requestMasterBESync();
        }
        return false;
    }

    @Unique
    private static int tfcr$availableSlot(IItemHandler handler, ItemStack out, int reserved) {
        var sample = out.copy();
        for (int i = 0; i < handler.getSlots(); i++) {
            if (i != reserved && handler.insertItem(i, sample, true).isEmpty()) return i;
        }
        return -1;
    }
}
