package com.tfcr.expeditions;

import net.dries007.tfc.common.component.food.FoodCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import static com.tfcr.expeditions.Expeditions.text;

/** One bed per survivor. Check the assembled bed on use, with no chunk tickets or offline ticking. */
final class MoonPlot {
    // TFCR sets items.jug.jugCapacity to 100 mB. Keep both outputs atomic.
    private static final int WATER_MB = 100;
    private static final long CYCLE = WinterClock.DAY / 4;
    private static final ResourceLocation SOIL = ResourceLocation.parse("rocketnautics:lunar_regolith");
    private static final ResourceLocation POTATO = ResourceLocation.parse("tfc:food/potato");

    static int hoursLeft(CompoundTag d, long now) {
        return d.contains("bed") ? (int)Math.clamp((d.getLong("ripe") - now + 999) / 1000, 0, 6) : -1;
    }
    private static int note(ServerPlayer p, String suffix, Object... args) {
        p.sendSystemMessage(text("last." + suffix, args));
        return 0;
    }

    static void interact(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        // Respect cancelled interactions and never treat ordinary block use or the offhand
        // replay as a second harvest. Only the loaded block under the player's feet counts.
        var p = event.getEntity();
        var world = p.level();
        if (event.getHand() != InteractionHand.MAIN_HAND || !p.getMainHandItem().isEmpty()
                || !p.isShiftKeyDown() || !p.isAlive() || !p.mayBuild() || p.isCreative() || p.isSpectator()
                || !world.dimension().location().equals(Crossing.MOON)
                || !event.getPos().equals(p.blockPosition().below())
                || !BuiltInRegistries.BLOCK.getKey(world.getBlockState(event.getPos()).getBlock()).equals(SOIL)) return;
        var hand = Crossing.item(p.getOffhandItem());
        if (!hand.equals("tfc:seeds/potato") && !hand.equals("tfc:ceramic/jug")) return;
        if (world.isClientSide ? !IceAge.storyVisible() : !IceAge.exodus(p.getServer())) return;
        if (p instanceof ServerPlayer sp && !(p instanceof net.neoforged.neoforge.common.util.FakePlayer))
            Crossing.tend(sp);
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(world.isClientSide));
        event.setCanceled(true);
    }

    static int use(ServerPlayer p, CompoundTag d, long now) {
        BlockPos feet = p.blockPosition();
        var world = p.serverLevel();
        var pos = feet.below();
        var hand = p.getOffhandItem();
        if (!Survey.ground(p) || !BuiltInRegistries.BLOCK.getKey(world.getBlockState(pos).getBlock()).equals(SOIL))
            return note(p,"floor");
        var base = world.getBlockState(pos.below());
        var id = BuiltInRegistries.BLOCK.getKey(base.getBlock());
        if (!base.is(Blocks.MAGMA_BLOCK) && !(id.getNamespace().equals("tfc") && id.getPath().startsWith("rock/magma/")))
            return note(p,"magma");
        if ((Camp.inspect(world,feet) & (Camp.ROOF|Camp.WALLS)) != (Camp.ROOF|Camp.WALLS)) return note(p,"house");
        if (world.getBrightness(LightLayer.BLOCK, feet) < 8) return note(p,"dark");
        boolean same = d.contains("bed") && pos.asLong() == d.getLong("bed");
        if (!same) {
            if (!Crossing.item(hand).equals("tfc:seeds/potato")) return note(p,"seed");
            // Moving an existing bed costs another seed and forfeits its old harvest.
            hand.shrink(1);
            d.putLong("bed", pos.asLong());
            d.putLong("ripe", now + CYCLE);
            note(p,"planted");
            return 6;
        }
        int wait = hoursLeft(d, now);
        if (wait > 0) return note(p,"wait",wait);
        if (hand.getCount() != 1 || !Crossing.item(hand).equals("tfc:ceramic/jug")) return note(p,"jug");
        var jug = hand.copy().getCapability(Capabilities.FluidHandler.ITEM);
        var drink = new FluidStack(Fluids.WATER, WATER_MB);
        if (jug == null || jug.getTanks() == 0 || !jug.getFluidInTank(0).isEmpty() || jug.fill(drink,IFluidHandler.FluidAction.SIMULATE) != WATER_MB) return note(p,"jug");
        var crop = BuiltInRegistries.ITEM.getOptional(POTATO);
        if (crop.isEmpty() || jug.fill(drink,IFluidHandler.FluidAction.EXECUTE) != WATER_MB) return note(p,"jug");
        var food = FoodCapability.setCreatedNow(new ItemStack(crop.get(), 4));
        d.putLong("ripe", now + CYCLE);
        p.setItemInHand(InteractionHand.OFF_HAND, jug.getContainer());
        if (!p.addItem(food) && !food.isEmpty()) p.drop(food, false);
        note(p,"picked");
        return 7;
    }
    private MoonPlot() {}
}
