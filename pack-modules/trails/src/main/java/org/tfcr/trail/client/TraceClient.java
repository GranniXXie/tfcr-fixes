package org.tfcr.trail.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.BitSet;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.tfcr.trail.TraceNetwork;
import org.tfcr.trail.TraceNetwork.Mark;

/** A client-main-thread cache of the latest nearby traces. Never places blocks or spawns entities. */
@EventBusSubscriber(modid = "tfcr_trails", value = Dist.CLIENT)
public final class TraceClient {
    private static final int[] EARTH = {0x1A130D, 0x332215, 0x987448};
    private static final int[] SNOW = {0x354C64, 0x617993, 0xD4EAFF};
    private static final int[] BLOOD = {0x70080D, 0xBD1118, 0xDA3924};
    private static final int[] BLOOD_ON_SNOW = {0x630816, 0x9E101B, 0xC72F26};
    private static final Stamp[] EMPTY = new Stamp[0];
    private static Stamp[] stamps = EMPTY;
    private static int packets, marks, blood, snow, drawn, drawnBlood;

    private TraceClient() {}

    /** Client-thread diagnostics. Draw counts are submissions before the GPU depth test. */
    public static int packetCount() { return packets; }
    public static int markCount() { return marks; }
    public static int bloodCount() { return blood; }
    public static int snowCount() { return snow; }
    public static int drawnCount() { return drawn; }
    public static int drawnBloodCount() { return drawnBlood; }

    @SubscribeEvent
    public static void login(ClientPlayerNetworkEvent.LoggingIn event) {
        clear();
        packets = 0;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        packets = 0;
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) clear();
    }

    private static void clear() {
        stamps = EMPTY;
        marks = blood = snow = drawn = drawnBlood = 0;
    }

    @SubscribeEvent
    public static void receive(TraceNetwork.Received event) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        var listener = mc.getConnection();
        if (level == null || listener == null || listener.getConnection() != event.connection
            || !level.dimension().location().equals(event.dimension)) return;

        // ClientLevel.hasChunk itself always reports true in 1.21.1.
        BitSet accepted = new BitSet(event.marks.size());
        replace(event.marks, pos -> level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
            ? LevelRenderer.getLightColor(level, pos) : -1, accepted);
        event.applied(accepted);
    }

    static void replace(List<Mark> incoming, ToIntFunction<BlockPos> lightAt) {
        replace(incoming, lightAt, new BitSet());
    }

    private static void replace(List<Mark> incoming, ToIntFunction<BlockPos> lightAt, BitSet accepted) {
        packets++;
        if (incoming.isEmpty()) {
            clear();
            return;
        }
        // Draw counters still describe the last rendered frame until the next render event.
        marks = incoming.size();
        blood = snow = 0;
        var next = new ArrayList<Stamp>(marks);
        for (int i = 0; i < incoming.size(); i++) {
            Mark mark = incoming.get(i);
            if (mark.blood()) blood++;
            if (mark.snow()) snow++;
            if (!Double.isFinite(mark.x()) || !Double.isFinite(mark.y()) || !Double.isFinite(mark.z())
                || !Float.isFinite(mark.yaw()) || !Float.isFinite(mark.alpha()) || mark.alpha() <= 0) continue;
            int light = lightAt.applyAsInt(BlockPos.containing(mark.x(), mark.y() + .01, mark.z()));
            if (light >= 0) {
                next.add(Stamp.prepare(mark, light));
                accepted.set(i);
            }
        }
        stamps = next.toArray(EMPTY);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        drawn = drawnBlood = 0;
        if (stamps.length == 0) return;
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        // Vanilla's untextured, lit, translucent quads retain the normal depth test.
        RenderType layer = RenderType.textBackground();
        BufferBuilder out = null;
        for (Stamp stamp : stamps) {
            if (camera.y <= stamp.y || !event.getFrustum().isVisible(stamp.bounds)) continue;
            if (out == null) out = Tesselator.getInstance().begin(layer.mode(), layer.format());
            stamp.draw(out, pose, camera);
            drawn++;
            if (stamp.blood) drawnBlood++;
        }
        if (out != null) layer.draw(out.buildOrThrow());
    }

    private record Stamp(double x, double y, double z, boolean blood, AABB bounds, TraceShape shape,
                         float cos, float sin, int light, int alpha, int[] palette) {
        static Stamp prepare(Mark m, int light) {
            TraceShape shape = TraceShape.select(m.style(), m.blood());
            int[] palette = m.blood() ? (m.snow() ? BLOOD_ON_SNOW : BLOOD) : (m.snow() ? SNOW : EARTH);
            double angle = Math.toRadians(m.yaw());
            double x = m.x(), y = m.y() + (m.blood() ? .006 : .004), z = m.z();
            var box = new AABB(x - .35, y - .01, z - .35, x + .35, y + .01, z + .35);
            return new Stamp(x, y, z, m.blood(), box, shape,
                (float) Math.cos(angle) * shape.scale(), (float) Math.sin(angle) * shape.scale(),
                light, Math.round(Math.min(m.alpha(), 1) * 255) << 24, palette);
        }

        void draw(VertexConsumer out, Matrix4f pose, Vec3 camera) {
            // Subtract in double precision before conversion, even at distant world coordinates.
            float dx = (float) (x - camera.x), dy = (float) (y - camera.y), dz = (float) (z - camera.z);
            for (TraceShape.Band b : shape.bands()) {
                int color = alpha | palette[b.tone()];
                vertex(out, pose, dx, dy, dz, b.left(), b.back(), color);
                vertex(out, pose, dx, dy, dz, b.leftTip(), b.front(), color);
                vertex(out, pose, dx, dy, dz, b.rightTip(), b.front(), color);
                vertex(out, pose, dx, dy, dz, b.right(), b.back(), color);
            }
        }

        private void vertex(VertexConsumer out, Matrix4f pose, float dx, float dy, float dz,
                            float across, float forward, int color) {
            float x = dx + across * cos - forward * sin, z = dz + across * sin + forward * cos;
            // At AFTER_BLOCK_ENTITIES the camera rotation is already in the model-view.
            // Skip the temporary Vector3f on the normal, identity pose stack.
            if ((pose.properties() & Matrix4fc.PROPERTY_IDENTITY) != 0) out.addVertex(x, dy, z);
            else out.addVertex(pose, x, dy, z);
            out.setColor(color).setLight(light);
        }
    }
}
