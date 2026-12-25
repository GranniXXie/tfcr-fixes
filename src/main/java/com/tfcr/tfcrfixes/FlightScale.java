package com.tfcr.tfcrfixes;

/** Signal units stay relative to the original build height, including in NBT. */
public final class FlightScale {
    public static final int TOP = 20_000;
    public static final int CRUISE = 2_000;
    // Overworld on this pack is -64..320, giving a maximum ratio of 52.25.
    public static final float MAX_RATIO = (TOP + 64) / 384.0f;

    private FlightScale() {}

    public static float bound(float value) {
        return Float.isFinite(value) ? Math.clamp(value, 0.0f, MAX_RATIO) : 0.0f;
    }

    public static float ratio(int bottom, int buildTop, int top) {
        return Math.clamp((float) (top - bottom) / (buildTop - bottom), 1.0f, MAX_RATIO);
    }

    public static float adjust(float position, int span, int step) {
        return Math.clamp((float) (Math.round(position * span) + step) / span, 0.0f, 1.0f);
    }
}
