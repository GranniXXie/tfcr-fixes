package com.tfcr.expeditions;

import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;

/** ESTFC snow sprites bake the green blades in and strip tint indices. Build separate
 * frost variants during atlas load, keeping the original sprites for normal saves. */
@EventBusSubscriber(modid = Expeditions.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class FrostedPlants implements SpriteSource {
    private static final SpriteSourceType TYPE = new SpriteSourceType(MapCodec.unit(new FrostedPlants()));
    private static volatile Map<String, ResourceLocation> variants = Map.of();

    public interface LocalModel {
        void tfcr$frost();
    }

    @SubscribeEvent
    public static void register(RegisterSpriteSourceTypesEvent event) {
        event.register(Expeditions.id("frosted_plants"), TYPE);
    }

    @Override public SpriteSourceType type() { return TYPE; }

    @Override public void run(ResourceManager manager, Output output) {
        var ids = new HashMap<String, ResourceLocation>();
        manager.listResources("textures/block/plant", file -> file.getNamespace().equals("estfc")
                && file.getPath().endsWith(".png")).forEach((file, resource) -> {
            String path = TEXTURE_ID_CONVERTER.fileToId(file).getPath();
            var id = Expeditions.id("frost/" + path);
            ids.put(path, id);
            output.add(id, loader -> {
                var copy = loader.loadSprite(id, resource);
                if (copy == null) return null;
                var image = copy.getOriginalImage();
                boolean changed = false;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int before = image.getPixelRGBA(x, y), after = frost(before);
                        if (before == after) continue;
                        image.setPixelRGBA(x, y, after);
                        changed = true;
                    }
                }
                if (changed) return copy;
                copy.close();
                return null; // SpriteLoader discards absent sprites.
            });
        });
        variants = Map.copyOf(ids);
    }

    // NativeImage is ABGR. Keep silhouette, blue-white snow and flower colours.
    static int frost(int pixel) {
        int r = pixel & 255, g = pixel >> 8 & 255, b = pixel >> 16 & 255;
        if ((pixel >>> 24) == 0 || g + 8 < r || g - b < 8
                || (r >= 200 && g >= 200 && b >= 200)) return pixel;
        int light = (54 * r + 183 * g + 19 * b) >> 8;
        int stem = (3 * light + 160) >> 2;
        return (pixel & 0xFF000000) | (stem + 12) << 16 | (stem + 6) << 8 | stem;
    }

    public static TextureAtlasSprite select(TextureAtlas atlas, TextureAtlasSprite original) {
        if (original == null) return null;
        var id = variants.get(original.contents().name().getPath());
        if (id == null) return original;
        var sprite = atlas.getSprite(id);
        return sprite.contents().name().equals(id) ? sprite : original;
    }
}
