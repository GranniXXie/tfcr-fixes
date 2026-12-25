package com.tfcr.fieldnotes;

import java.util.function.IntConsumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** One persisted bit per tip and a personal opt-out. Never grants quest progress or authority. */
final class Guidance {
    static final int MUTE = 1 << 30;
    static final int VALID = (1 << 15) - 1;
    private static final String DATA = "tfcr_guidance_v1";
    static IntConsumer receive = mask -> {};

    record State(int value) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FieldNotes.ID, "guidance"));
        @Override public Type<State> type() { return TYPE; }
    }
    record Read(int value) implements CustomPacketPayload {
        static final Type<Read> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FieldNotes.ID, "read_tip"));
        @Override public Type<Read> type() { return TYPE; }
    }
    static void init() {
        NeoForge.EVENT_BUS.addListener(Guidance::login);
    }
    private static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            int bits = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(DATA);
            PacketDistributor.sendToPlayer(player, new State(bits & (MUTE | VALID)));
        }
    }
    static void register(PayloadRegistrar n) {
        n.playToClient(State.TYPE, StreamCodec.composite(ByteBufCodecs.VAR_INT, State::value, State::new),
                (msg, ctx) -> receive.accept(msg.value()));
        n.playToServer(Read.TYPE, StreamCodec.composite(ByteBufCodecs.VAR_INT, Read::value, Read::new),
                (msg, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer p)) return;
                    var root = p.getPersistentData();
                    var persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
                    int before = persisted.getInt(DATA);
                    // Discovery bits only accumulate. Muting can be changed at any time.
                    int after = ((before | msg.value()) & VALID) | (msg.value() & MUTE);
                    if (after != before) {
                        persisted.putInt(DATA, after);
                        root.put(Player.PERSISTED_NBT_TAG, persisted);
                    }
                });
    }
    private Guidance() {}
}
