package com.tfcr.expeditions;

/** Only live, five-second samples contribute. Calendar jumps never apply missed damage. */
final class FaunaExposure {
    static final int SAMPLE_TICKS = 100;
    static final int WARNING = 12, FIRST_HIT = 36, INTERVAL = 6;
    static final int UNAFFECTED = Integer.MIN_VALUE;

    static boolean exposed(float temperature, int limit, boolean roof, boolean fire) {
        return limit != UNAFFECTED && !(roof && fire) && temperature + (roof ? 10 : 0) < limit;
    }

    // Keep cycling through the six sample phases after the first hit, even in an endless winter.
    static int next(int previous, boolean cold) {
        int value = Math.clamp(previous, 0, FIRST_HIT + INTERVAL - 1);
        if (!cold) return Math.max(0, value - 4);
        return value + 1 == FIRST_HIT + INTERVAL ? FIRST_HIT : value + 1;
    }

    private FaunaExposure() {}
}
