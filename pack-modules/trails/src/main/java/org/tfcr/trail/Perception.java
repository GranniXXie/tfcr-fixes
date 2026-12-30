/*
 * Adapted from Wildlands 1.0.1+mc1.21.11, Copyright (c) 2026 16zk.
 * SPDX-License-Identifier: MIT
 * Port of Senses.perceive, PlayerNoise, HuntSpecies, Weather and Camouflage.
 * TFCR2 changes: immutable snapshots, species mapping and externally supplied wind.
 */
package org.tfcr.trail;

/** One player and one animal. No world reads, entity references or mutable state. */
public final class Perception {
    private Perception() {}

    /**
     * Position is player minus animal in blocks. Facing is the animal's horizontal
     * head direction. Wind points downwind and its magnitude is the wind strength.
     * Speed is smoothed horizontal blocks/tick. The three scales multiply ranges
     * and default to 1. Rain, cover, posture and camouflage are applied here.
     */
    public record Sample(double dx, double dy, double dz, double facingX, double facingZ,
                         double windX, double windZ, double speed, boolean sight,
                         boolean sneaking, boolean sprinting, boolean tallGrass,
                         boolean raining, boolean camouflage, double visionScale,
                         double hearingScale, double scentScale) {}

    /** Normal difficulty suspicion gain per four-tick observation, in points. */
    public record Score(double vision, double hearing, double scent, double total) {}

    private static final Score NONE = new Score(0, 0, 0, 0);
    private static final double COS_HALF_FOV = Math.cos(Math.toRadians(150));

    // HuntSpecies.<clinit>, in blocks. The caller controls which mobs participate.
    private enum Profile {
        DEER(28, 24, 44), ROE_DEER(24, 26, 40), BOAR(14, 22, 40),
        MOOSE(22, 20, 36), BISON(16, 20, 44),
        PHEASANT(16, 12, 0), PARTRIDGE(18, 16, 0);

        final double sight, hearing, smell;

        Profile(double sight, double hearing, double smell) {
            this.sight = sight;
            this.hearing = hearing;
            this.smell = smell;
        }
    }

    private static Profile profile(String mobId) {
        return switch (mobId) {
            case "tfc:deer", "tfc:caribou", "tfc:bongo" -> Profile.DEER;
            case "tfc:gazelle" -> Profile.ROE_DEER;
            case "tfc:boar" -> Profile.BOAR;
            case "tfc:moose" -> Profile.MOOSE;
            case "tfc:bison", "tfc:wildebeest" -> Profile.BISON;
            case "tfc:pheasant", "tfc:turkey", "tfc:peafowl" -> Profile.PHEASANT;
            case "tfc:grouse" -> Profile.PARTRIDGE;
            default -> null;
        };
    }

    /** Apply once per player per tick. Use zero displacement for the first tick. */
    public static double smoothSpeed(double previous, double displacement) {
        return 0.7 * validSpeed(previous) + 0.3 * validSpeed(displacement);
    }

    private static double validSpeed(double speed) {
        return speed >= 0 && speed <= 2 ? speed : 0;
    }

    public static Score score(String mobId, Sample sample) {
        Profile p = profile(mobId);
        if (p == null) return NONE;

        double horizontalSq = sample.dx * sample.dx + sample.dz * sample.dz;
        double horizontal = Math.sqrt(horizontalSq);
        double distance = Math.sqrt(horizontalSq + sample.dy * sample.dy);
        double speed = validSpeed(sample.speed);
        boolean moving = speed > 0.03;

        double vision = 0;
        if (sample.sight && inView(sample, horizontal)) {
            double range = p.sight * sample.visionScale;
            if (sample.sneaking) range *= 0.45;
            else if (sample.sprinting) range *= 1.25;
            if (sample.tallGrass) range *= 0.5;
            if (sample.raining) range *= 0.85;
            // Boolean camouflage means all four pieces match the surroundings.
            if (sample.camouflage) range *= speed > 0.13f ? 0.775 : 0.55;
            vision = gain(distance, range, moving ? 14 : 3);
        }

        double hearing = 0;
        if (moving) {
            double noise = speed > 0.2 ? 1 : sample.sneaking ? 0.12 : 0.45;
            double range = p.hearing * sample.hearingScale * (sample.raining ? 0.65 : 1);
            hearing = gain(distance, range * noise, 10);
        }

        double scent = 0;
        double smell = p.smell * sample.scentScale * (sample.raining ? 0.55 : 1);
        if (horizontal > 0.01 && distance < smell) {
            double wind = Math.hypot(sample.windX, sample.windZ);
            // Scent travels from player to animal, opposite the position delta.
            double downwind = -(sample.dx * sample.windX + sample.dz * sample.windZ);
            if (wind > 0 && downwind > 0.7 * horizontal * wind) {
                scent = gain(distance, smell, 7 * Math.min(wind, 1));
            }
        }
        double total = vision + hearing + scent;
        return total == 0 ? NONE : new Score(vision, hearing, scent, total);
    }

    private static boolean inView(Sample s, double horizontal) {
        if (horizontal == 0) return true;
        double facing = Math.hypot(s.facingX, s.facingZ);
        return s.facingX * s.dx + s.facingZ * s.dz > COS_HALF_FOV * horizontal * facing;
    }

    private static double gain(double distance, double range, double maximum) {
        return distance < range && Double.isFinite(range) ? (1 - distance / range) * maximum : 0;
    }
}
