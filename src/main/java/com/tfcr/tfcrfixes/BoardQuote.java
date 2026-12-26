package com.tfcr.tfcrfixes;

import com.copycatsplus.copycats.content.copycat.board.CopycatBoardBlock;
import dev.rew1nd.sableschematicapi.api.blueprint.survival.BlueprintBlockCostContext;
import dev.rew1nd.sableschematicapi.api.blueprint.survival.BlueprintBlockCostRule;
import dev.rew1nd.sableschematicapi.api.blueprint.survival.BlueprintBuildBlockPayload;
import dev.rew1nd.sableschematicapi.api.blueprint.survival.CostLine;
import dev.rew1nd.sableschematicapi.api.blueprint.survival.CostQuote;
import dev.rew1nd.sableschematicapi.api.blueprint.survival.CostTiming;
import dev.rew1nd.sableschematicapi.survival.BlueprintBlockCostRules;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** A catwalk places a three-face board. Copycats can share a single cladding item across faces. */
public final class BoardQuote implements BlueprintBlockCostRule {
    private static final ResourceLocation BOARD = ResourceLocation.parse("copycats:copycat_board");
    private static final ResourceLocation BASE = ResourceLocation.parse("create:copycat_base");
    private static final ResourceLocation ID = ResourceLocation.parse("tfcr_fixes:board_panels");
    private static final ResourceLocation SKIN = ResourceLocation.parse("sable_schematic_api:copycats_material_item");

    private BoardQuote() {}

    public static void register(IEventBus bus) {
        bus.addListener(BoardQuote::setup);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var board = BuiltInRegistries.BLOCK.get(BOARD);
            if (board instanceof CopycatBoardBlock) {
                // The upstream generic Copycats rule has priority 1000.
                BlueprintBlockCostRules.register(board, 1001, new BoardQuote());
            }
        });
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public CostQuote quotePlacement(BlueprintBuildBlockPayload payload, BlueprintBlockCostContext context) {
        var original = BlueprintBlockCostRules.quoteDefaultPlacement(payload, context);
        int faces = 0;
        for (var prop : CopycatBoardBlock.PROPERTY_BY_DIRECTION.values()) {
            if (payload.state().getValue(prop)) faces++;
        }
        if (faces <= 1 || original.lines().size() != 1) return original;
        var line = original.lines().getFirst();
        var panels = new CostLine(line.ruleId(), line.stack().copyWithCount(faces), line.description());
        return new CostQuote(List.of(panels), original.timing(), original.severity());
    }

    @Override
    public CostQuote quoteNbtLoad(BlueprintBuildBlockPayload payload, BlueprintBlockCostContext context) {
        var tag = payload.effectiveBlockEntityTag();
        var result = CostQuote.empty(CostTiming.COMMIT);
        if (tag == null) return result;
        boolean multi = tag.contains("material_data", Tag.TAG_COMPOUND);
        var entries = multi ? tag.getCompound("material_data") : tag;
        var keys = multi ? new TreeSet<>(entries.getAllKeys()) : List.of("");
        var paid = new HashSet<Item>();
        var fallback = new LinkedHashMap<Item, BlockState>();
        var level = context.level();
        for (String key : keys) {
            var part = multi ? entries.getCompound(key) : tag;
            var item = ItemStack.parseOptional(level.registryAccess(), part.getCompound(multi ? "consumedItem" : "Item"));
            if (!item.isEmpty()) {
                // Preserve every paid stack and all of its components exactly as captured.
                paid.add(item.getItem());
                result = result.merge(CostQuote.of(new CostLine(SKIN, item, item.getHoverName()), CostTiming.COMMIT));
                continue;
            }
            var material = part.getCompound(multi ? "material" : "Material");
            if (!material.contains("Name", Tag.TAG_STRING)) continue;
            var state = NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), material);
            if (!state.isAir() && !BASE.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
                fallback.putIfAbsent(state.getBlock().asItem(), state);
            }
        }
        // Some older blueprints store an appearance without its consumed stack.
        // Resolve these only after all paid faces have been seen, independent of key order.
        for (var entry : fallback.entrySet()) {
            if (!paid.contains(entry.getKey())) {
                result = result.merge(BlueprintBlockCostRules.quotePlacementForState(entry.getValue(), context)
                    .withTiming(CostTiming.COMMIT));
            }
        }
        return result.compact();
    }
}
