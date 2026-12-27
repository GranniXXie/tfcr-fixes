package com.tfcr.expeditions;

import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Expeditions.ID)
public final class Expeditions {
    public static final String ID = "tfcr_expeditions";
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredItem<Item> LOG = ITEMS.register("field_log", Logbook::new);
    private static Consumer<CompoundTag> open = ignored -> {};

    public Expeditions(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) ->
            event.enqueueWork(() -> { java.util.Objects.requireNonNull(IceAge.RULE); }));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, IceAge::starting);
        NeoForge.EVENT_BUS.addListener(IceAge::stopped);
        NeoForge.EVENT_BUS.addListener(WinterClock::start);
        NeoForge.EVENT_BUS.addListener(WinterClock::tick);
        NeoForge.EVENT_BUS.addListener(Whiteout::food);
        NeoForge.EVENT_BUS.addListener(Expeditions::login);
        NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
                if (e.getEntity() instanceof ServerPlayer p && IceAge.active(p.server)) { Winter.leave(p); Crossing.leave(p); }
            });
        if (FMLEnvironment.dist == Dist.CLIENT) LogScreen.initClient();
        bus.addListener(Expeditions::register);
        NeoForge.EVENT_BUS.addListener(Expeditions::tick);
        if (FMLEnvironment.dist == Dist.CLIENT) open = LogScreen::open;
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    static Component text(String suffix, Object... args) {
        return Component.translatable("expedition." + ID + "." + suffix, args);
    }

    public record Page(CompoundTag data) implements CustomPacketPayload {
        static final Type<Page> TYPE = new Type<>(id("field_page"));
        @Override public Type<Page> type() { return TYPE; }
    }

    public record Season(boolean winter, long origin) implements CustomPacketPayload {
        static final Type<Season> TYPE = new Type<>(id("world_season"));
        @Override public Type<Season> type() { return TYPE; }
    }

    private static void login(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !(p instanceof net.neoforged.neoforge.common.util.FakePlayer))
            sendSeason(p);
    }

    static void sendSeason(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new Season(IceAge.active(p.server), WinterClock.origin()));
    }

    private static void register(RegisterPayloadHandlersEvent event) {
        var network = event.registrar("3");
        network.playToClient(Season.TYPE, StreamCodec.composite(ByteBufCodecs.BOOL, Season::winter, ByteBufCodecs.VAR_LONG, Season::origin, Season::new),
            (update, ctx) -> IceAge.sync(update.winter(), update.origin()));
        network.playToClient(Page.TYPE, StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Page::data, Page::new),
            (page, ctx) -> open.accept(page.data()));
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.tickCount % 20 != 0) {
            if (IceAge.exodus(p.server)) Crossing.touchdown(p);
            return;
        }
        if (IceAge.exodus(p.server)) Crossing.observe(p, false);
        else if (IceAge.active(p.server)) Winter.observe(p, false);
        else Survey.visit(p);
    }

    private static final class Logbook extends Item {
        Logbook() { super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON)); }
        @Override public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer p && !p.getCooldowns().isOnCooldown(this)) {
                p.getCooldowns().addCooldown(this, 8);
                if (!IceAge.active(p.server)) {
                    var pos = p.blockPosition();
                    p.displayClientMessage(text("here", pos.getX(), pos.getY(), pos.getZ()), true);
                    return InteractionResultHolder.success(player.getItemInHand(hand));
                }
                CompoundTag view = IceAge.exodus(p.server) ? Crossing.observe(p, true) : Winter.observe(p, true);
                if (view != null) PacketDistributor.sendToPlayer(p, new Page(view));
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), world.isClientSide);
        }
    }
}
