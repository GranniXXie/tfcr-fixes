package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.latvian.mods.kubejs.client.highlight.HighlightRenderer;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** build.381: renderAfterLevel updates depth even when worldChain.draw will immediately return. */
@Mixin(value = HighlightRenderer.class, remap = false)
public abstract class KubeJSIdleWorldDepthMixin {
    // Only the world call. GUI depth still clears and rebinds the main target immediately
    // afterwards. Do not skip clearInput: it resets this frame's flags before entities render.
    @WrapWithCondition(method = "updateDepth(Lnet/minecraft/client/Minecraft;)V",
            at = @At(value = "INVOKE", ordinal = 0, target =
                    "Ldev/latvian/mods/kubejs/client/highlight/HighlightRenderer$ShaderChain;"
                    + "clearDepth(Lnet/minecraft/client/Minecraft;Z)V"), remap = false)
    private boolean tfcr_fixes$needsWorldDepth(HighlightRenderer.ShaderChain chain, Minecraft mc, boolean copy) {
        HighlightRenderer renderer = (HighlightRenderer) (Object) this;
        return !copy || chain != renderer.worldChain || renderer.guiChain == null
                || mc.level == null || mc.player == null || mc.screen != null || mc.getOverlay() != null
                || renderer.actualKey || renderer.mode != HighlightRenderer.Mode.NONE
                || !renderer.hoveredSlots.isEmpty() || !renderer.highlightedBlocks.isEmpty()
                || !renderer.highlightedEntities.isEmpty() || renderer.cancelBlockHighlight
                || chain.renderAnything().isTrue() || renderer.guiChain.renderAnything().isTrue();
    }
}
