package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A second recipe with identical work steps existed in earlier packs. Resolve
 * that ID only where Create matches a workpiece and reads its tooltip. No
 * inventory sweep or NBT edits. The next real operation writes the new ID.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe", remap = false)
public abstract class MechanismSequenceMixin {
    @Unique private static final ResourceLocation tfcr$oldSequence =
            ResourceLocation.fromNamespaceAndPath("kubejs", "sequenced_assembly/precision_mechanism");
    @Unique private static final ResourceLocation tfcr$newSequence =
            ResourceLocation.fromNamespaceAndPath("create", "sequenced_assembly/precision_mechanism");
    @Unique private static final String TFCR_SEQUENCE_ID =
            "Lcom/simibubi/create/content/processing/sequenced/SequencedAssemblyRecipe$SequencedAssembly;"
            + "id()Lnet/minecraft/resources/ResourceLocation;";

    @ModifyExpressionValue(method = "appliesTo", at = @At(value = "INVOKE", target = TFCR_SEQUENCE_ID))
    private ResourceLocation tfcr$continueWorkpiece(ResourceLocation id) {
        return tfcr$oldSequence.equals(id) ? tfcr$newSequence : id;
    }

    @ModifyExpressionValue(method = "addToTooltip", at = @At(value = "INVOKE", target = TFCR_SEQUENCE_ID))
    private static ResourceLocation tfcr$readWorkpiece(ResourceLocation id) {
        return tfcr$oldSequence.equals(id) ? tfcr$newSequence : id;
    }
}
