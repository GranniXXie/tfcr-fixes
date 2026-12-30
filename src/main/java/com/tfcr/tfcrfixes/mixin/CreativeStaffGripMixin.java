package com.tfcr.tfcrfixes.mixin;

import com.tfcr.tfcrfixes.DragImpactWindow;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.physics_staff.PhysicsStaffServerHandler$DragSession", remap = false)
public abstract class CreativeStaffGripMixin implements DragImpactWindow.Grip {
    @Unique private static final ResourceLocation TFCR_STAFF =
            ResourceLocation.fromNamespaceAndPath("simulated", "creative_physics_staff");
    @Shadow @Final private UUID playerUUID;
    @Shadow @Final private ServerSubLevel subLevel;
    @Shadow private boolean markedForRemoval;
    @Shadow private PhysicsConstraintHandle constraint;

    @Inject(method = "physicsTick(Ldev/ryanhcode/sable/sublevel/system/SubLevelPhysicsSystem;)V",
            at = @At("RETURN"), require = 1)
    private void tfcr$collectGrip(SubLevelPhysicsSystem system, CallbackInfo ci) {
        if (system instanceof DragImpactWindow window && system == SubLevelPhysicsSystem.currentlySteppingSystem
                && system.getLevel() == subLevel.getLevel() && system.getLevel().getServer().isSameThread()
                && tfcr$holds(subLevel) && constraint.isValid()) window.tfcr$addGrip(this);
    }

    @Override public boolean tfcr$holds(ServerSubLevel ship) {
        // onRemoved() clears constraint, including a STOP_DRAG between collection and contact.
        if (ship != subLevel || markedForRemoval || constraint == null || ship.isRemoved()) return false;
        var level = ship.getLevel();
        var player = level.getServer().getPlayerList().getPlayer(playerUUID);
        return player != null && player.serverLevel() == level && player.isAlive() && !player.isRemoved()
                && player.isCreative() && (TFCR_STAFF.equals(BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()))
                || TFCR_STAFF.equals(BuiltInRegistries.ITEM.getKey(player.getOffhandItem().getItem())));
    }
}
