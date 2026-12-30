package tfcr.leaf;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/** Runs before the target is defined. Never resolve a renderer or a game class here. */
public final class LeafGate implements MixinCanceller {
    static final String OLD = "com.example.opticore.mixin.sodium.MixinSodiumBlockRenderer";
    static final String TARGET = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer";
    static final String BRIDGE = "tfcr.leaf.mixin.LeafRendererMixin";

    private static boolean original(String name, String hash) {
        String path = name.replace('.', '/') + ".class";
        try (InputStream stream = LeafGate.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) return false;
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes());
            return HexFormat.of().formatHex(digest).equals(hash);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new IllegalStateException("TFCR leaf compatibility: cannot verify " + path, ex);
        }
    }

    @Override
    public boolean shouldCancel(List<String> targets, String mixin) {
        if (!OLD.equals(mixin) && !BRIDGE.equals(mixin)) return false;
        if (targets.size() != 1 || !TARGET.equals(targets.getFirst().replace('/', '.'))) return false;
        boolean known = original(OLD, Pins.OPTICORES) && original(TARGET, Pins.SODIUM)
                && original("net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext",
                            Pins.CONTEXT);
        System.getLogger("tfcr_leaf").log(System.Logger.Level.INFO,
                "TFCR leaf check: {0}, verified pair={1}", mixin, known);
        return OLD.equals(mixin) ? known : !known;
    }
}
