package com.tfcr.expeditions.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tfcr.expeditions.IceFloor;
import com.yukimods.firmalifehardcore.util.CellarSpace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Ice modifies the cellar reading. Decay, stacking and shelf eligibility remain
 * with FirmaLife. In particular there is no fourth, permanent preservation tier.
 */
@Mixin(value = CellarSpace.class, remap = false)
public abstract class ColdStoreMixin implements IceFloor {
    @Unique private int tfcr$floor;
    @Unique private int tfcr$blue;
    @Shadow public boolean valid;
    @Shadow public abstract boolean isGreenhouse();

    @Override public void tfcr$resetFloor() { tfcr$floor = tfcr$blue = 0; }
    @Override public void tfcr$floorTile(boolean blue) {
        tfcr$floor++;
        if (blue) tfcr$blue++;
    }
    @Override public int tfcr$blueTiles() { return tfcr$blue; }
    @Override public int tfcr$floorArea() { return tfcr$floor; }
    @Override public float tfcr$cooling() {
        if (tfcr$blue == 0 || !valid || isGreenhouse()) return 0;
        // At least four blocks for full effect, even in a very small cellar.
        return 8.0F * tfcr$blue / Math.max(4, tfcr$floor);
    }

    @ModifyReturnValue(method = {"getEffectiveTemperature", "getAverageTemperature"}, at = @At("RETURN"))
    private float tfcr$applyColdStore(float reading) {
        return reading - tfcr$cooling();
    }
}
