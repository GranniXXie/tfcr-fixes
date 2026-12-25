package com.tfcr.tfcrfixes.mixin;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Core 1.5 migrates enabledItems to disabledItems, then deletes the legacy
 * value. Jupiter 2.3.3 still sees its list spec and tries to copy a null list.
 * Omit only the obsolete editor row. Never write defaults back to the file.
 */
@Pseudo
@Mixin(targets = "com.iafenvoy.jupiter.compat.forgeconfigspec.NightConfigHolder", remap = false)
public abstract class MigratedStorageConfigMixin {
    @Shadow @Final private String modId;

    @ModifyExpressionValue(method = "buildGroup", at = @At(value = "INVOKE",
            target = "Lcom/electronwill/nightconfig/core/UnmodifiableConfig;entrySet()Ljava/util/Set;"), require = 0)
    private Set<? extends UnmodifiableConfig.Entry> tfcr$activeSettings(
            Set<? extends UnmodifiableConfig.Entry> rows, String id, Component title,
            UnmodifiableConfig defaults, CommentedConfig values) {
        if (!"sophisticatedcore".equals(modId) || values == null || values.contains("enabledItems")
                || !values.contains("disabledItems")) return rows;
        var active = new LinkedHashSet<UnmodifiableConfig.Entry>();
        for (var row : rows) if (!row.getKey().equals("enabledItems")) active.add(row);
        return active;
    }
}
