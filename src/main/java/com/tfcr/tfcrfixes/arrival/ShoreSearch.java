package com.tfcr.tfcrfixes.arrival;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

/** Rank a fixed number of chunk probes without asking the level to generate terrain. */
public final class ShoreSearch {
    private ShoreSearch() {}
    @FunctionalInterface public interface LandMask { boolean test(int blockX, int blockZ); }

    public record Offset(int x, int z) {}
    private record Site(Offset at, int cost) {}
    private static final List<Offset> BASE = List.of(
        new Offset(0, 0), new Offset(1, 0), new Offset(-1, 0), new Offset(0, 1), new Offset(0, -1),
        new Offset(3, 3), new Offset(-3, -3), new Offset(3, -3), new Offset(-3, 3),
        new Offset(7, 0), new Offset(-7, 0), new Offset(0, 7), new Offset(0, -7),
        new Offset(10, 10), new Offset(10, -10), new Offset(-10, 10), new Offset(-10, -10));
    private static final int WINDOW = 10;

    /** The predicate samples the in-memory map. Real block checks still decide each landing. */
    public static List<Offset> order(int x, int z, LandMask land) {
        if (land == null) return BASE;
        var candidates = new ArrayList<Site>();
        // Sample four quarter points per chunk, close to the default eight blocks per map pixel.
        // Work in block space so that a different map scale does not change the search budget.
        int x0 = x & ~15;
        int z0 = z & ~15;
        for (int dx = -WINDOW; dx <= WINDOW; dx++) {
            for (int dz = -WINDOW; dz <= WINDOW; dz++) {
                if (dx == 0 && dz == 0) continue;
                int cx = x0 + dx * 16 + 8;
                int cz = z0 + dz * 16 + 8;
                int count = 0;
                for (int sx = -4; sx <= 4; sx += 8)
                    for (int sz = -4; sz <= 4; sz += 8)
                        if (land.test(cx + sx, cz + sz)) count++;
                if (count != 0) {
                    int a = cx - x, b = cz - z;
                    // Slightly favour the interior over the very edge of an island.
                    candidates.add(new Site(new Offset(dx, dz), a * a + b * b + (4 - count) * 480));
                }
            }
        }
        if (candidates.isEmpty()) return BASE;
        candidates.sort(Comparator.comparingInt(Site::cost));
        var result = new LinkedHashSet<Offset>();
        result.add(BASE.getFirst());
        for (Site candidate : candidates) {
            result.add(candidate.at);
            if (result.size() == 10) break;
        }
        // Reserve probes beyond the first shoreline in case map and terrain disagree.
        for (int i = 5; i < BASE.size() && result.size() < BASE.size(); i++) result.add(BASE.get(i));
        for (Offset offset : BASE) {
            if (result.size() == BASE.size()) break;
            result.add(offset);
        }
        return List.copyOf(result);
    }
}
