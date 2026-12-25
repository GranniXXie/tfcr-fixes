package com.tfcr.tfcrfixes.client;

import dev.atl4s.harness.HarnessClient;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** The harness draws the line. Use one wrist position for both its end and the driver's arm. */
public final class DrivingPose {
    private static final boolean PRESENT = ModList.get().isLoaded("aeronautics_harness");
    private static final Map<Player, Integer> LAST_DRAW = new WeakHashMap<>();

    private DrivingPose() {}

    private static boolean eligible(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.isShiftKeyDown() && !p.isSleeping()
                && !p.isFallFlying() && !p.isSwimming() && !p.isUsingItem();
    }

    public static void apply(PlayerModel<?> model, Player p, float age) {
        if (!PRESENT || !p.isHolding(Items.LEAD) || !eligible(p) || age <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() == p && mc.options.getCameraType().isFirstPerson()) return;
        // Off-hand sessions only become visible to observers through the actual hitch renderer.
        int elapsed = p.tickCount - LAST_DRAW.getOrDefault(p, -100);
        if (!(elapsed >= 0 && elapsed <= 2) && !(p.getMainHandItem().is(Items.LEAD)
                && HarnessClient.hidesDrivingLead(p, p.getMainHandItem(), p.getMainArm() == HumanoidArm.LEFT))) return;
        for (var hand : InteractionHand.values()) {
            var held = p.getItemInHand(hand);
            if (!held.isEmpty() && !held.is(Items.LEAD)) continue;
            int side = side(p, hand);
            var arm = side > 0 ? model.rightArm : model.leftArm;
            arm.xRot = -angle(p, age, side);
            arm.yRot = -side * 0.14F;
            arm.zRot = 0;
            (side > 0 ? model.rightSleeve : model.leftSleeve).copyFrom(arm);
        }
    }

    private static int side(Player p, InteractionHand hand) {
        return (p.getMainArm() == HumanoidArm.RIGHT) == (hand == InteractionHand.MAIN_HAND) ? 1 : -1;
    }

    // Small movements at rest. The outside wrist yields and the inside rein shortens in a turn.
    private static float angle(Player p, float age, int side) {
        float turn = Mth.clamp(Mth.wrapDegrees(p.getYHeadRot() - p.yBodyRot) / 55f, -1f, 1f);
        float travel = Mth.clamp((float)Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 6, 0f, 1f);
        return 1.09F - side * turn * 0.17F
                + 0.026F * Mth.sin(age * 0.12F + side * 0.35F)
                + travel * (0.08F * Mth.sin(age * 0.54F + side * 0.38F) + 0.03F * Mth.sin(age * 1.08F));
    }

    public static Vec3 wrist(Player driver, float partial, InteractionHand hand, Vec3 original) {
        Minecraft mc = Minecraft.getInstance();
        if ((mc.getCameraEntity() == driver && mc.options.getCameraType().isFirstPerson())
                || !driver.isHolding(Items.LEAD) || !eligible(driver)) return original;
        LAST_DRAW.put(driver, driver.tickCount);
        int side = side(driver, hand);
        float pitch = angle(driver, driver.tickCount + partial, side);
        Vec3 forward = Vec3.directionFromRotation(0, Mth.rotLerp(partial, driver.yBodyRotO, driver.yBodyRot));
        Vec3 right = forward.cross(new Vec3(0, 1, 0));
        double reach = 0.59 * Mth.sin(pitch);
        // Offset relative to Harness 0.2.0's projected eye position, including Sable's transform.
        return original.add(forward.scale(reach * Mth.cos(0.14F) - 0.20))
                .add(right.scale(-side * reach * Mth.sin(0.14F)))
                .add(0, 0.72 - 0.245 - 0.59 * Mth.cos(pitch), 0);
    }
}
