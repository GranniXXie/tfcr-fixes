/*
 * SPDX-License-Identifier: MIT
 * Adapted from Wildlands 1.0.1+mc1.21.11, Copyright (c) 2026 16zk.
 * Sources: WoundZone, Wounds.locate, BodyPlan, HuntEntities, HuntSpecies and HuntedBody.
 * TFCR adaptations: TFC entity dimensions, finite segment, explicit misses and hit parameter.
 */
package org.tfcr.trail;

/** Server-independent geometry for a single Minecraft entity snapshot. */
public final class Impact {
    private Impact() {}

    /** World coordinates in blocks. Yaw is body yaw in degrees (0 faces +Z, 90 faces -X). */
    public record Ray(double x0, double y0, double z0, double x1, double y1, double z1,
                      double centerX, double feetY, double centerZ,
                      double width, double height, double yaw) {}

    /** t in [0,1] identifies the selected sample on the supplied segment. */
    public record Hit(String zone, boolean vital, boolean clean, double t) {}

    private enum Zone {
        HEAD("head", true), HEART("heart", true), LUNGS("lungs", true), GUT("gut", false),
        MUSCLE("muscle", false), LEG("leg", false), WING("wing", false);

        final String id;
        final boolean clean;

        Zone(String id, boolean clean) {
            this.id = id;
            this.clean = clean;
        }

        Hit at(double distance, double length) {
            // WoundZone.isClean() is exactly the three zones called vital in TFCR.
            return new Hit(id, clean, clean, Math.clamp(distance / length, 0.0, 1.0));
        }
    }

    // Wildlands reference dimensions, BodyPlan extents and standing head sphere, in blocks.
    private record Shape(double width, double height, double back, double front,
                         double belly, double top, double half, double headForward,
                         double headHeight, double headRadius, boolean bird) {}

    private static final Shape DEER = new Shape(.9, 1.6, -.63, .75, .56, 1.23, .28, 1.05, 1.65, .32, false);
    private static final Shape ROE = new Shape(.7, 1.15, -.41, .41, .46, .89, .19, .66, 1.10, .23, false);
    private static final Shape BOAR = new Shape(.9, .95, -.66, .55, .24, .95, .31, .85, .6, .35, false);
    private static final Shape MOOSE = new Shape(1.4, 2.3, -.88, .88, 1.04, 2.13, .41, 1.6, 2.05, .42, false);
    private static final Shape BISON = new Shape(1.5, 2, -.93, .76, .76, 1.95, .42, 1.2, 1.2, .5, false);
    private static final Shape PHEASANT = new Shape(.5, .6, -.23, .2, .18, .45, .14, .22, .52, .12, true);
    private static final Shape PARTRIDGE = new Shape(.4, .45, -.23, .19, .13, .45, .16, .22, .5, .1, true);

    private static Shape shape(String id) {
        return switch (id) {
            case "tfc:deer", "tfc:caribou", "tfc:bongo" -> DEER;
            case "tfc:gazelle" -> ROE;
            case "tfc:boar" -> BOAR;
            case "tfc:moose" -> MOOSE;
            case "tfc:bison", "tfc:wildebeest" -> BISON;
            case "tfc:pheasant", "tfc:turkey", "tfc:peafowl" -> PHEASANT;
            case "tfc:grouse" -> PARTRIDGE;
            default -> null;
        };
    }

    /** Returns null for an unsupported mob, invalid sample or miss. Does not extrapolate. */
    public static Hit locate(String mobId, Ray ray) {
        if (mobId == null || ray == null) return null;
        Shape p = shape(mobId);
        double w = ray.width, h = ray.height;
        if (p == null || !(w > 0 && h > 0) || !Double.isFinite(w + h) || !Double.isFinite(ray.yaw)) {
            return null;
        }
        double x = ray.x0 - ray.centerX, y = ray.y0 - ray.feetY, z = ray.z0 - ray.centerZ;
        double dx = ray.x1 - ray.x0, dy = ray.y1 - ray.y0, dz = ray.z1 - ray.z0;
        double len2 = dx * dx + dy * dy + dz * dz;
        if (len2 < 1e-6 || !Double.isFinite(len2) || !Double.isFinite(x)
                || !Double.isFinite(y) || !Double.isFinite(z)) return null;
        double length = Math.sqrt(len2);
        dx /= length;
        dy /= length;
        dz /= length;

        // TFC owns collision. Even at diagonal yaw, keep samples inside its actual world AABB.
        double edge = w * .5;
        Span entity = clip(new Span(0, length), z, y, x, dz, dy, dx, -edge, edge, 0, h, edge);
        if (entity == null) return null;
        double yaw = ray.yaw % 360;
        double angle = Math.toRadians(yaw);
        double sin = Math.sin(angle), cos = Math.cos(angle);
        if (yaw % 90 == 0) { // Exact cardinal axes keep parallel tangencies on the closed slabs.
            sin = Math.rint(sin);
            cos = Math.rint(cos);
        }
        double f = -sin * x + cos * z, side = -cos * x - sin * z;
        double df = -sin * dx + cos * dz, ds = -cos * dx - sin * dz;

        // Fit the source interval [back, head centre] onto [-width/2, width/2].
        double back = -edge, front = back + w * ((p.front - p.back) / (p.headForward - p.back));
        double belly = h * (p.belly / p.height), top = h * Math.min(1, p.top / p.height);
        double half = w * (p.half / p.width);
        if (!(front > back && top > belly && half > 0)) return null;
        Span body = clip(entity, f, y, side, df, dy, ds, back, front, belly, top, half);

        // Cap the standing sphere with HuntedBody's height and radius for non-Wildlands models.
        double headY = h * Math.min(.85, p.headHeight / p.height);
        double radius = Math.min(Math.min(.20 * h, .32 * w),
                p.headRadius * Math.min(w / p.width, h / p.height));
        double closest = Math.clamp((edge - f) * df + (headY - y) * dy - side * ds, entity.in, entity.out);
        double hf = f + df * closest - edge, hy = y + dy * closest - headY, hs = side + ds * closest;
        if (hf * hf + hy * hy + hs * hs <= radius * radius
                && (body == null || closest <= body.in + 2 * half + .1)) {
            return Zone.HEAD.at(closest, length);
        }
        if (body == null) {
            Span legs = clip(entity, f, y, side, df, dy, ds, back, front, 0, belly, half + .05);
            if (legs == null) return null;
            return (belly > .05 ? Zone.LEG : Zone.MUSCLE).at(legs.in, length);
        }

        // Wounds.locate supplies 0.7 for ordinary projectiles. WoundZone uses at most 25 samples.
        double end = Math.min(body.out, body.in + .7);
        double step = Math.max(.005, (end - body.in) / 24);
        Zone best = Zone.MUSCLE;
        double selected = body.in;
        double position = body.in;
        for (int i = 0; i <= 24 && position <= end + 1e-6; i++, position += step) {
            double d = Math.min(position, end);
            Zone zone = organ((f + df * d - back) / (front - back),
                              (y + dy * d - belly) / (top - belly),
                              Math.abs(side + ds * d) / half);
            if (zone.ordinal() < best.ordinal()) {
                best = zone;
                selected = d;
                if (best == Zone.HEART) break;
            }
        }
        if (p.bird && best == Zone.MUSCLE && y + dy * body.in > (belly + top) / 2) best = Zone.WING;
        return best.at(selected, length);
    }

    private static Zone organ(double u, double v, double w) {
        if (u > .73 && u < .89 && v > .12 && v < .42 && w < .50) return Zone.HEART;
        if (u > .60 && u < .92 && v > .32 && v < .85 && w < .75) return Zone.LUNGS;
        if (u > .18 && u < .58 && v > .05 && v < .65 && w < .85) return Zone.GUT;
        return Zone.MUSCLE;
    }

    private record Span(double in, double out) {}

    /** Closed slab intersection in block distances. The selector above uses open organ bounds. */
    private static Span clip(Span span, double f, double y, double side, double df, double dy, double ds,
                             double back, double front, double bottom, double top, double half) {
        double in = span.in, out = span.out;
        for (int axis = 0; axis < 3; axis++) {
            double origin = axis == 0 ? f : axis == 1 ? y : side;
            double direction = axis == 0 ? df : axis == 1 ? dy : ds;
            double lo = axis == 0 ? back : axis == 1 ? bottom : -half;
            double hi = axis == 0 ? front : axis == 1 ? top : half;
            if (Math.abs(direction) < 1e-9) {
                if (origin < lo || origin > hi) return null;
            } else {
                double a = (lo - origin) / direction, b = (hi - origin) / direction;
                in = Math.max(in, Math.min(a, b));
                out = Math.min(out, Math.max(a, b));
                if (in > out) return null;
            }
        }
        // Starting on a face and moving out can yield -0.0. Math.clamp orders it below +0.0.
        return new Span(in, Math.max(0.0, out));
    }
}
