package com.tfcr.tfcrfixes.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Restore Cookery 1.7's per-skewer choice inside KTFCC 1.4.1's takeout overwrite. */
@Mixin(value = StockpotBlockEntity.class, remap = false)
abstract class StockpotSyrupMixin {
    @Shadow private ResourceLocation recipeId;
    @Shadow private int takeoutCount;
    @Shadow private int syrupUses;
    @Shadow private ItemStack getSyrupResult(Level level, ItemStack held) { throw new AssertionError(); }
    @Shadow private void resetAfterTakeout() { throw new AssertionError(); }
    @Shadow private void sendActionBarMessage(LivingEntity cook, String key, Object... args) {
        throw new AssertionError();
    }

    @Inject(method = "takeOutProduct(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void tfcr$serveSyrup(Level level, LivingEntity cook, ItemStack held,
                                  CallbackInfoReturnable<Boolean> cir) {
        // Old KTFCC pots can carry stale SyrupUses even into a dynamic soup.
        if (recipeId == null || !"kaleidoscope_cookery".equals(recipeId.getNamespace())
                || !recipeId.getPath().startsWith("stockpot/sugar_syrup_")
                || !ModList.get().isLoaded("ktfcc")) return;

        var pot = (StockpotBlockEntity) (Object) this;
        if (pot.hasLid() || pot.getStatus() != 3 || pot.getResult().isEmpty()
                || takeoutCount <= 0 || takeoutCount > StockpotBlockEntity.MAX_TAKEOUT_COUNT
                || cook == null || held != cook.getMainHandItem()) {
            cir.setReturnValue(false);
            return;
        }

        // An unresolved recipe must never fall back to a bowl and the preview dish.
        // A disassembled moving pot can have one recorded serving and no SyrupUses.
        var holder = level.getRecipeManager().byKey(recipeId).orElse(null);
        if (holder == null || !(holder.value() instanceof StockpotRecipe recipe)
                || !recipe.syrup() || !recipe.soupBase().equals(pot.getSoupBaseId())
                || !pot.getResult().is(recipe.result().getItem())
                || takeoutCount > recipe.ingredients().stream().filter(ingredient -> !ingredient.isEmpty()).count()
                || (syrupUses < takeoutCount && !(syrupUses == 0 && takeoutCount == 1))) {
            cir.setReturnValue(false);
            return;
        }

        // Resolve locally for this click. Keep the pot's recipe, preview and liquid intact.
        var dish = held.isEmpty() ? ItemStack.EMPTY : getSyrupResult(level, held);
        if (dish.isEmpty()) {
            if (!level.isClientSide()) {
                sendActionBarMessage(cook, "tip.kaleidoscope_cookery.stockpot.need_fruit_skewer");
            }
            cir.setReturnValue(false);
            return;
        }

        if (!level.isClientSide()) {
            // KTFCC only decremented TakeoutCount. Never restore servings from SyrupUses.
            held.shrink(1);
            takeoutCount--;
            syrupUses = takeoutCount;
            if (takeoutCount == 0) resetAfterTakeout();
            ItemUtils.getItemToLivingEntity(cook, dish);
            level.playSound(null, pot.getBlockPos(), SoundEvents.HONEY_BLOCK_HIT, SoundSource.BLOCKS, 0.8f, 1f);
            pot.refresh();
        }
        cir.setReturnValue(true);
    }
}
