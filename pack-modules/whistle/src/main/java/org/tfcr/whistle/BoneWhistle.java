package org.tfcr.whistle;

import java.util.List;
import java.util.UUID;
import net.dries007.tfc.common.entities.livestock.horse.TFCHorse;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(BoneWhistle.ID)
public final class BoneWhistle {
    public static final String ID = "tfcr_whistle";
    private static final String BINDING = ID + ":binding";
    private static final Logger LOG = LoggerFactory.getLogger(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredItem<Item> WHISTLE = ITEMS.registerItem("bone_whistle",
        properties -> new ItemWhistle(properties.stacksTo(1)));

    public BoneWhistle(IEventBus bus) {
        ITEMS.register(bus);
        var events = NeoForge.EVENT_BUS;
        events.addListener(EventPriority.LOWEST, BoneWhistle::interact);
        events.addListener(WhistleData::join);
        events.addListener(WhistleData::move);
        events.addListener(WhistleData::leave);
        events.addListener(BoneWhistle::logout);
        events.addListener(BoneWhistle::dimension);
        events.addListener(WakeRequest::tick);
        events.addListener(EventPriority.LOWEST, RecallGuard::expire);
        events.addListener(WakeRequest::stop);
    }

    private static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WakeRequest.cancel(player);
    }

    private static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WakeRequest.cancel(player);
    }

    private static CompoundTag binding(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(BINDING);
    }

    static UUID horseId(ServerPlayer player, ItemStack stack) {
        if (!stack.is(WHISTLE.get()) || stack.getCount() != 1) return null;
        CompoundTag tag = binding(stack);
        if (!tag.hasUUID("Owner") || !player.getUUID().equals(tag.getUUID("Owner")) || !tag.hasUUID("Horse")) return null;
        return tag.getUUID("Horse");
    }

    static boolean canCall(ServerPlayer player) {
        return !(player instanceof FakePlayer) && !player.isRemoved() && player.isAlive() && !player.isSpectator()
            && !player.isSleeping() && !player.isPassenger() && !player.isVehicle() && !HorseSafety.onShip(player);
    }

    private static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!event.getItemStack().is(WHISTLE.get()) || !(event.getTarget() instanceof TFCHorse horse)) return;
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getItemInHand(event.getHand());
        if (!canCall(player) || !stack.is(WHISTLE.get()) || stack.getCount() != 1 ||
                !player.canInteractWithEntity(horse, 0) || player.serverLevel() != horse.level()) {
            tell(player, "busy");
            return;
        }
        if (!binding(stack).isEmpty() && horseId(player, stack) == null) {
            tell(player, "borrowed");
            return;
        }
        if (!validate(player, horse)) return;
        WakeRequest.cancel(player);
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Owner", player.getUUID());
        tag.putUUID("Horse", horse.getUUID());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(BINDING, tag));
        WhistleData.get(player.server).mark(horse);
        tell(player, "bound", horse.getName());
        LOG.info("Whistle bound player={} horse={}", player.getUUID(), horse.getUUID());
    }

    private static boolean validate(ServerPlayer player, TFCHorse horse) {
        if (!horse.isAlive() || horse.isRemoved() || horse.level() != player.serverLevel()) {
            tell(player, "missing");
        } else if (!horse.isTamed()) {
            tell(player, "wild");
        } else if (horse.getOwnerUUID() == null) {
            tell(player, "ride");
        } else if (!player.getUUID().equals(horse.getOwnerUUID())) {
            tell(player, "other");
        } else if (horse.isVehicle() || horse.isPassenger() || horse.getLeashData() != null || horse.isNoAi()
                || horse.isSleeping() || HorseSafety.onShip(horse)) {
            tell(player, "busy");
        } else if (!HorseSafety.permitted(player, horse.blockPosition())) {
            tell(player, "claim");
        } else {
            return true;
        }
        return false;
    }

    static void tell(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message." + ID + "." + key, args), true);
    }

    static boolean cooling(ServerPlayer player, WhistleData data) {
        long left = data.remaining(player.getUUID(), player.server.overworld().getGameTime());
        if (left == 0) return false;
        tell(player, "cooldown", (left + 19) / 20);
        return true;
    }

    private static void request(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        UUID id = horseId(player, stack);
        if (id == null) {
            tell(player, binding(stack).isEmpty() ? "unbound" : "borrowed");
            return;
        }
        if (player.isShiftKeyDown() && player.isAlive() && !player.isSpectator() && !(player instanceof FakePlayer)) {
            WakeRequest.cancel(player);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.remove(BINDING));
            tell(player, "unbound_done");
            LOG.info("Whistle unbound player={} horse={}", player.getUUID(), id);
            return;
        }
        if (!canCall(player)) {
            tell(player, "busy");
            return;
        }
        WhistleData data = WhistleData.get(player.server);
        if (data.requests.containsKey(player.getUUID())) {
            tell(player, "waiting");
            return;
        }
        ServerLevel world = player.serverLevel();
        Entity loaded = world.getEntity(id);
        if (loaded instanceof TFCHorse horse) {
            call(player, horse, data);
            return;
        }
        WhistleData.Location position = data.find(id);
        if (position == null || loaded != null) {
            tell(player, "missing");
            return;
        }
        if (!position.dimension().equals(world.dimension().location().toString())) {
            tell(player, "dimension");
            return;
        }
        if (cooling(player, data)) return;
        ChunkPos chunk = new ChunkPos(position.chunk());
        if (!world.getWorldBorder().isWithinBounds(chunk) || !HorseSafety.permitted(player, chunk.getMiddleBlockPosition(0))) {
            tell(player, "claim");
            return;
        }
        if (data.requests.size() >= 8 || world.areEntitiesLoaded(position.chunk())) {
            tell(player, "missing");
            return;
        }
        data.requests.put(player.getUUID(), new WakeRequest(player, hand, id, chunk));
        tell(player, "waiting");
    }

    static void call(ServerPlayer player, TFCHorse horse, WhistleData data) {
        if (!validate(player, horse)) return;
        data.mark(horse);
        if (horse.distanceToSqr(player) < 64 * 64) {
            if (!HorseSafety.approach(player, horse)) {
                tell(player, "path");
                return;
            }
            horse.playSound(SoundEvents.HORSE_AMBIENT, 1.0F, 1.0F);
            tell(player, "coming");
            return;
        }
        if (cooling(player, data)) return;
        ServerLevel world = player.serverLevel();
        Vec3 point = HorseSafety.landing(player, horse);
        if (point == null) {
            tell(player, "unsafe");
            return;
        }
        BlockPos from = horse.blockPosition();
        horse.getNavigation().stop();
        horse.teleportTo(point.x, point.y, point.z);
        if (world.getEntity(horse.getUUID()) != horse || !horse.isAlive() || horse.position().distanceToSqr(point) > 0.01) {
            tell(player, "missing");
            return;
        }
        horse.setDeltaMovement(Vec3.ZERO);
        horse.fallDistance = 0;
        horse.hasImpulse = true;
        data.mark(horse);
        data.startCooldown(player.getUUID(), player.server.overworld().getGameTime());
        LOG.info("Whistle recall player={} horse={} level={} from={} to={}",
            player.getUUID(), horse.getUUID(), world.dimension().location(), from, horse.blockPosition());
        tell(player, "arrived");
    }

    private static final class ItemWhistle extends Item {
        private ItemWhistle(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            String key = binding(stack).isEmpty() ? "unbound" : "hint";
            lines.add(Component.translatable("message." + ID + "." + key));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer serverPlayer) request(serverPlayer, hand);
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
    }
}
