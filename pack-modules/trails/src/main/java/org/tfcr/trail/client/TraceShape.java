package org.tfcr.trail.client;

/** Original planar silhouettes. Each band is a back and a front span, in local +Z order. */
record TraceShape(float scale, Band... bands) {
    record Band(float back, float left, float right, float front, float leftTip, float rightTip, int tone) {}

    // A thin rim on one edge suggests displaced earth or the lip of a depression in snow.
    private static final int DEEP = 0, BODY = 1, RIM = 2;

    private static final TraceShape HOOF = new TraceShape(1f / 38,
        new Band(-6, -4, -2, -5, -5, -1, RIM),
        new Band(-6,  2,  4, -5,  1,  5, RIM),
        new Band(-5, -5, -1,  1, -5, -.6f, BODY),
        new Band(-5,  1,  5,  1, .6f,  5, BODY),
        new Band( 1, -5, -.6f,  6, -2, -.5f, DEEP),
        new Band( 1, .6f,  5,   6, .5f, 2, DEEP));

    private static final TraceShape PAW = new TraceShape(1f / 39,
        new Band(-6, -3,  3, -5, -4, 4, RIM),
        new Band(-5, -4,  4, -2, -4, 4, BODY),
        new Band(-2, -4,  4,  1, -2, 2, DEEP),
        new Band( 0, -6, -4,  3, -7, -4, BODY),
        new Band( 3, -7, -4,  4, -6, -4, DEEP),
        new Band( 0,  4,  6,  3,  4, 7, BODY),
        new Band( 3,  4,  7,  4,  4, 6, DEEP),
        new Band( 2, -3, -.5f,  5, -3.5f, -.5f, BODY),
        new Band( 5, -3.5f, -.5f, 7, -2.5f, -1, DEEP),
        new Band( 2, .5f, 3, 5, .5f, 3.5f, BODY),
        new Band( 5, .5f, 3.5f, 7, 1, 2.5f, DEEP));

    private static final TraceShape BIRD = new TraceShape(1f / 43,
        new Band(-5, -2, -1, -2, -1, 1, BODY),
        new Band(-2, -1, 1, 0, -2, 2, RIM),
        new Band( 0, -2, -1, 4, -6, -5, BODY),
        new Band( 0,  1,  2, 4,  5,  6, BODY),
        new Band( 0, -1,  1, 7, -.6f, .6f, DEEP));

    private static final TraceShape LARGE_HOOF = new TraceShape(1f / 34,
        new Band(-8, -6, -4, -6, -6, -3, BODY),
        new Band(-8,  4,  6, -6,  3,  6, BODY),
        new Band(-4, -5, -2, -3, -7, -1, RIM),
        new Band(-4,  2,  5, -3,  1,  7, RIM),
        new Band(-3, -7, -1,  3, -6, -.7f, BODY),
        new Band(-3,  1,  7,  3, .7f, 6, BODY),
        new Band( 3, -6, -.7f, 7, -4, -1, DEEP),
        new Band( 3, .7f, 6,  7, 1, 4, DEEP));

    private static final TraceShape DROPS = new TraceShape(1f / 38,
        new Band(-7,  2,  4, -5,  1,  3, BODY),
        new Band(-5, -6, -5, -4, -6, -5, RIM),
        new Band(-4, -2,  0, -2, -4,  3, DEEP),
        new Band(-2, -4,  3,  1, -3,  4, BODY),
        new Band( 1, -3,  4,  3, -2,  2, BODY),
        new Band( 3, -2,  2,  5, -1,  0, RIM),
        new Band( 0,  5,  7,  2,  5,  6, DEEP),
        new Band( 4, -6, -4,  6, -7, -6, BODY),
        new Band( 6,  1,  2,  8,  1,  2, BODY));

    static TraceShape select(int style, boolean blood) {
        if (blood) return DROPS;
        return switch (style) {
            case 1 -> PAW;
            case 2 -> BIRD;
            case 3 -> LARGE_HOOF;
            default -> HOOF;
        };
    }
}
