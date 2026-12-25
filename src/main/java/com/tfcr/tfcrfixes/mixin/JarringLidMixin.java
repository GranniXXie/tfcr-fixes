package com.tfcr.tfcrfixes.mixin;

import com.eerussianguy.firmalife.common.blockentities.JarringStationBlockEntity;
import net.dries007.tfc.common.items.TFCItems;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use the same jar and lid data as Jammies' direct vat interaction. */
@Mixin(value = JarringStationBlockEntity.class, remap = false)
public abstract class JarringLidMixin {
    @Unique
    private static DataComponentType<?> tfcr$lid() {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("jammies", "lid"));
    }

    @Inject(method = "isItemValid", at = @At("RETURN"), cancellable = true)
    private void tfcr$requireLid(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && !stack.is(TFCItems.EMPTY_JAR_WITH_LID.get()) && tfcr$lid() != null) {
            result.setReturnValue(false);
        }
    }

    // An old save may already have lidless jars. Leave them untouched and retrievable.
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/items/ItemStackHandler;"
            + "getStackInSlot(I)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack tfcr$checkJar(ItemStackHandler slots, int slot) {
        ItemStack jar = slots.getStackInSlot(slot);
        return jar.isEmpty() || jar.is(TFCItems.EMPTY_JAR_WITH_LID.get()) || tfcr$lid() == null
                ? jar : ItemStack.EMPTY;
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/items/ItemStackHandler;"
            + "setStackInSlot(ILnet/minecraft/world/item/ItemStack;)V"))
    private static void tfcr$fillOne(ItemStackHandler slots, int slot, ItemStack serving) {
        tfcr$copyLid(tfcr$lid(), slots.getStackInSlot(slot), serving);
        slots.setStackInSlot(slot, serving);
    }

    @Unique
    private static <T> void tfcr$copyLid(DataComponentType<T> key, ItemStack emptyJar, ItemStack serving) {
        if (key == null) return;
        T lid = emptyJar.get(key);
        if (lid != null) serving.set(key, lid);
    }
}
