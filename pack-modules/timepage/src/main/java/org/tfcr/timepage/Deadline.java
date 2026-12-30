package org.tfcr.timepage;

/** The anchor is the calendar tick minus the elapsed story ticks, including any administrative changes. */
record Deadline(long target, int days, boolean shortDay) {
    static final long DAY = 24_000L;
    static final long SPAN = 360L * DAY;

    static Deadline read(boolean active, long origin, long now) {
        if (!active || origin == Long.MIN_VALUE || origin > Long.MAX_VALUE - SPAN) return null;
        long target = origin + SPAN;
        long remaining = now <= origin ? SPAN : now >= target ? 0L : target - now;
        int days = (int) ((remaining + DAY - 1) / DAY);
        return new Deadline(target, days, remaining > 0 && remaining < DAY);
    }

    String label() {
        if (days == 0) return "arrived";
        if (shortDay) return "under_day";
        return days == 1 ? "one_day" : "days";
    }
}
