package com.tfcr.tfcrfixes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tfcr.tfcrfixes.WildClimate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import untamedwilds.entity.ISpecies;

/** Preserve the upstream decision first. Only unused TFC worldgen candidates get a habitat lookup. */
@Pseudo
@Mixin(targets = "untamedwilds.entity.ComplexMob", remap = false)
public abstract class WildSpeciesMixin {
    @WrapOperation(method = "finalizeSpawn", at = @At(value = "INVOKE",
            target = "Luntamedwilds/entity/ISpecies;setSpeciesByBiome(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/MobSpawnType;)I"))
    private int tfcr$chooseSpecies(ISpecies animal, Holder<Biome> biome, MobSpawnType reason,
                                   Operation<Integer> select, @Local(argsOnly = true) ServerLevelAccessor region) {
        int variant = select.call(animal, biome, reason);
        if (variant != 99 || reason != MobSpawnType.CHUNK_GENERATION || !(animal instanceof Mob mob)) return variant;
        var key = biome.unwrapKey().orElse(null);
        if (key == null || !key.location().getNamespace().equals("tfc")) return variant;
        var habitat = WildClimate.habitat(region, mob, key.location().getPath());
        if (habitat == null) return variant;
        var analogue = region.registryAccess().registryOrThrow(Registries.BIOME).getHolder(habitat).orElse(null);
        return analogue == null ? variant : select.call(animal, analogue, reason);
    }
}
