
/*
 * Movement and exposure adapted from Wildlands, 16zk (2026, MIT).
 * TrackBlock ages 0..3, one step in fair conditions, two when weathered.
 * No random-tick writes to farms or snow layers. The local census uses a clock.
 */
package org.tfcr.trail;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/** All fields crossing the executor boundary are values, never game objects. */
final class TrailMath {
    private TrailMath() {}
    record Target(UUID player, Perception.Sample snapshot) {}
    record Step(double x, double z, long at) {}
    record Surface(double x, double y, double z, boolean snow, boolean wet) {}
    record Sign(UUID animal, String species, double x, double y, double z, float yaw,
                int style, boolean blood, boolean snow, long born, long end) {
        double distance2(double px, double py, double pz) {
            double a=x-px, b=y-py, c=z-pz;
            return a*a+b*b+c*c;
        }
        int stage(long now) {
            return (int)Math.min(3, Math.max(0,now-born)*4/Math.max(1,end-born));
        }
    }
    // Blood renders above tracks. Bound each pick by the visible stamp, not the nearby trail.
    static Sign pick(Deque<Sign> signs, double x, double y, double z, long now) {
        return pick(signs, x, y, z, now, null);
    }

    static Sign pick(Deque<Sign> signs, double x, double y, double z, long now, java.util.Set<Sign> visible) {
        Sign match = null;
        double best = Double.POSITIVE_INFINITY;
        for (var it = signs.descendingIterator(); it.hasNext();) {
            Sign s = it.next();
            if ((visible != null && !visible.contains(s)) || s.end() <= now || Math.abs(s.y() - y) > .001
                || Math.floor(s.x()) != Math.floor(x) || Math.floor(s.z()) != Math.floor(z)) continue;
            double d = s.distance2(x, y, z);
            double radius = s.blood() ? .25 : .30;
            if (d > radius * radius) continue;
            if (match == null || (s.blood() != match.blood() ? s.blood() : d < best)) {
                match = s;
                best = d;
            }
        }
        return match;
    }

    record Observation(double vision, double hearing, double scent, double total, double alert,
                       boolean flee, double windX, double windZ, long tick) {}
    record Animal(UUID id, String species, double x, double z, Step last, Surface surface,
                  boolean bleeding, double prior, int elapsed, List<Target> targets) {}
    record Tuning(int life, double retain, double stride, double bloodStride, double alarm) {}
    record Result(UUID id, UUID closestThreat, Observation observation, Step step, Sign mark,
                  List<Target> observers) {
        // A score obtained by summing players is stale if any contributor has left.
        boolean current(java.util.function.Predicate<UUID> active) {
            for (Target t : observers) if (!active.test(t.player())) return false;
            return true;
        }
    }

    // A slow worker can return just as the previous winners come off cooldown.
    // Oldest due first keeps the tail eligible without increasing the path budget.
    static <T> void oldestFirst(List<T> waiting, java.util.function.ToLongFunction<T> due) {
        waiting.sort(java.util.Comparator.comparingLong(due));
    }

    static List<Result> solve(long now, Tuning rules, List<Animal> animals) {
        var results = new ArrayList<Result>(animals.size());
        for (Animal a : animals) {
            if (Thread.currentThread().isInterrupted()) break;
            Perception.Score best = null;
            Target focus = null;
            double sum = 0;
            for (var target : a.targets) {
                var score = Perception.score(a.species, target.snapshot);
                sum += score.total();
                if (best == null || score.total() > best.total()) {
                    best = score;
                    focus = target;
                }
            }
            if (focus == null) continue;
            var p = focus.snapshot;
            // Upstream suspicion is a four-tick recurrence. Preserve that time scale
            // when stagger, contention or a configured interval changes the cadence.
            double decay = Math.pow(0.9, a.elapsed / 4.0);
            double alarm = Math.min(400, a.prior*decay + sum*(1-decay)/0.1);
            boolean flee = best.total()>0 && (alarm > rules.alarm ||
                (best.total()>3 && p.dx()*p.dx()+p.dy()*p.dy()+p.dz()*p.dz()<25));
            Observation obs = new Observation(best.vision(),best.hearing(),best.scent(),sum,alarm,
                flee,p.windX(),p.windZ(),now);
            Surface ground = a.surface;
            Step last = a.last;
            Sign mark = null;
            if (last == null || now-last.at > 40 && Math.hypot(a.x-last.x,a.z-last.z)>8) {
                last = new Step(a.x,a.z,now);
            } else if (ground != null) {
                double dx = a.x-last.x, dz = a.z-last.z;
                double d2 = dx*dx+dz*dz, stride = a.bleeding ? rules.bloodStride : rules.stride;
                if (d2 >= stride*stride) {
                    // Never invent an unobserved path across a teleport or an unloaded area.
                    if (d2 <= 64) {
                        float yaw = (float)Math.toDegrees(Math.atan2(-dx,dz));
                        long duration = Math.round(rules.life*(ground.snow?rules.retain:1)/(ground.wet?2:1));
                        int style = switch (a.species) {
                            case "tfc:grouse","tfc:pheasant","tfc:turkey","tfc:peafowl" -> 2;
                            case "tfc:moose","tfc:bison","tfc:wildebeest" -> 3;
                            default -> 0;
                        };
                        mark = new Sign(a.id,a.species,ground.x,ground.y,ground.z,yaw,style,
                            a.bleeding,ground.snow,now,now+duration);
                    }
                    last = new Step(a.x,a.z,now);
                }
            }
            results.add(new Result(a.id,best.total()>0 ? focus.player : null,obs,last,mark,a.targets));
        }
        return List.copyOf(results);
    }
}
