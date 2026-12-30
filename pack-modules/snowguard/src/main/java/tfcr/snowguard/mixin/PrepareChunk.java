package tfcr.snowguard.mixin;

import tfcr.snowguard.SafeMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Registry;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.blending.BlendingData;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ChunkAccess.class,remap=false)
public abstract class PrepareChunk {
    @Shadow @Final private AttachmentHolder.AsField attachmentHolder;

    // Fill the final holder while its owner is constructed. Do not publish a lazy, racy map or
    // call a virtual method on a LevelChunk whose subclass fields are still uninitialized.
    @Inject(method="<init>",at=@At("RETURN"),require=1,allow=1)
    private void tfcrSnowGuard$prepare(ChunkPos pos, UpgradeData upgrades, LevelHeightAccessor context,
        Registry<Biome> biomes, long inhabited, LevelChunkSection[] sections, BlendingData blending,
        CallbackInfo ci) {
        if ((Object) this instanceof LevelChunk && context instanceof ClientLevel) {
            ((SafeMap.Owner) (Object) attachmentHolder).tfcrSnowGuard$prepareClientChunk();
        }
    }
}
