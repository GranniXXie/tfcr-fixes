package com.tfcr.fieldnotes;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The journal syncs on request. Sign-in transfers only the personal tip flags. */
@Mod(FieldNotes.ID)
public final class FieldNotes {
    public static final String ID = "tfcr_field_notes";
    private static final Map<ServerPlayer, Integer> RECENT = new WeakHashMap<>();
    static Consumer<Pages> display = ignored -> {};

    public FieldNotes(IEventBus bus) {
        Guidance.init();
        if (net.neoforged.fml.ModList.get().isLoaded("handson_tfc_fishing")) CatchNotes.init();
        bus.addListener(FieldNotes::register);
        if (FMLEnvironment.dist == Dist.CLIENT) NotebookClient.init(bus);
    }

    public record Open(boolean browse) implements CustomPacketPayload {
        static final Type<Open> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "open"));
        @Override public Type<Open> type() { return TYPE; }
    }

    public record Pages(CompoundTag content, String focus, boolean fresh) implements CustomPacketPayload {
        static final Type<Pages> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "pages"));
        @Override public Type<Pages> type() { return TYPE; }
    }

    private static void register(RegisterPayloadHandlersEvent event) {
        var network = event.registrar("2");
        Guidance.register(network);
        network.playToClient(Pages.TYPE, StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG, Pages::content, ByteBufCodecs.stringUtf8(256), Pages::focus,
                ByteBufCodecs.BOOL, Pages::fresh, Pages::new), (pages, ctx) -> display.accept(pages));
        network.playToServer(Open.TYPE, StreamCodec.composite(ByteBufCodecs.BOOL, Open::browse, Open::new),
                (request, ctx) -> {
                    if (!(ctx.player() instanceof ServerPlayer p) || !p.isAlive()) return;
                    int now = p.server.getTickCount();
                    Integer last = RECENT.get(p);
                    if (last != null && Integer.compareUnsigned(now - last, 8) < 0) return;
                    RECENT.put(p, now);
                    PacketDistributor.sendToPlayer(p, Journal.read(p, request.browse()));
                });
    }
}
