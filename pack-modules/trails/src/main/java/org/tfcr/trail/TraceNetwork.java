package org.tfcr.trail;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;

/** Only the server selects marks. An empty snapshot clears the previous one. */
public final class TraceNetwork {
    private static final int LIMIT = 160;

    private TraceNetwork() {}

    /** Surface height, Minecraft yaw, style (hoof, paw, bird, large hoof), opacity in [0,1]. */
    public record Mark(double x, double y, double z, float yaw, int style,
                       boolean blood, boolean snow, float alpha) {}

    public static void register(IEventBus bus) {
        bus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
            .executesOn(HandlerThread.MAIN).playToClient(Snapshot.TYPE, Snapshot.CODEC,
                (packet, context) -> NeoForge.EVENT_BUS.post(new Received(context.connection(), packet))));
    }

    public static void send(ServerPlayer player, List<Mark> marks) {
        PacketDistributor.sendToPlayer(player, new Snapshot(player.level().dimension().location(),
            marks.subList(0, Math.min(marks.size(), LIMIT))));
    }

    /** Delivered on the client main thread. No physical-client types are linked on the server. */
    public static final class Received extends Event {
        public final Connection connection;
        public final ResourceLocation dimension;
        public final List<Mark> marks;

        private Received(Connection connection, Snapshot snapshot) {
            this.connection = connection;
            this.dimension = snapshot.dimension;
            this.marks = snapshot.marks;
        }
    }

    record Snapshot(ResourceLocation dimension, List<Mark> marks) implements CustomPacketPayload {
        static final Type<Snapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("tfcr_trails", "traces"));
        static final StreamCodec<FriendlyByteBuf, Snapshot> CODEC = StreamCodec.ofMember(Snapshot::write, Snapshot::read);

        Snapshot {
            if (marks.size() > LIMIT) throw new IllegalArgumentException("Too many traces");
            marks = List.copyOf(marks); // Encoding may run after the caller has reused its list.
        }

        @Override public Type<Snapshot> type() { return TYPE; }

        private void write(FriendlyByteBuf buf) {
            buf.writeResourceLocation(dimension);
            buf.writeByte(marks.size());
            for (Mark m : marks) {
                buf.writeDouble(m.x);
                buf.writeDouble(m.y);
                buf.writeDouble(m.z);
                buf.writeFloat(m.yaw);
                buf.writeByte((m.style & 3) | (m.blood ? 4 : 0) | (m.snow ? 8 : 0));
                buf.writeFloat(m.alpha);
            }
        }

        private static Snapshot read(FriendlyByteBuf buf) {
            ResourceLocation dimension = buf.readResourceLocation();
            int count = buf.readUnsignedByte();
            if (count > LIMIT) throw new IllegalArgumentException("Too many traces");
            List<Mark> marks = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
                float yaw = buf.readFloat();
                int flags = buf.readUnsignedByte();
                marks.add(new Mark(x, y, z, yaw, flags & 3, (flags & 4) != 0, (flags & 8) != 0, buf.readFloat()));
            }
            return new Snapshot(dimension, marks);
        }
    }
}
