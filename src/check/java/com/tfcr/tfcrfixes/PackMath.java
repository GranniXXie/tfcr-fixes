package com.tfcr.tfcrfixes;

/** Fast checks independent of a world or rendering device. */
public final class PackMath {
    private static void require(boolean test, String message) {
        if (!test) throw new AssertionError(message);
    }

    private static void altitude() {
        // A flight-scale setting must round-trip to the same 1-block height as
        // the normalised, unmodified NBT and must not stretch legacy circuits.
        for (int top : new int[] {320, 2_000, 20_000}) {
            int span = top + 64;
            float ratio = FlightScale.ratio(-64, 320, top);
            for (int y = -64; y <= top; y++) {
                float raw = (y + 64) / 384f;
                float view = raw / ratio;
                require(Math.round(FlightScale.bound(view * ratio) * 384f) - 64 == y, "packet " + y);
                require(Math.round(view * span) - 64 == y, "scale " + y);
                for (int step : new int[] {-10, -1, 1, 10}) {
                    float adjusted = FlightScale.adjust(view, span, step);
                    int block = Math.round(FlightScale.bound(adjusted * ratio) * 384f) - 64;
                    require(block == Math.clamp(y + step, -64, top), "step " + y + " + " + step);
                }
            }
        }
        require(FlightScale.bound(Float.NaN) == 0 && FlightScale.bound(Float.POSITIVE_INFINITY) == 0, "non-finite");
        require(FlightScale.bound(91) == 52.25f && FlightScale.bound(-100) == 0, "packet cap");
    }

    private static void climate() throws InterruptedException {
        Object owner = new Object();
        var memo = ClimateMemo.forModel(owner);
        memo.daily(0, 8).put(20, 11f);
        memo.daily(0, 8).put(21, 13f);
        require(memo.daily(0, 8).get(20) == 11f && memo.daily(0, 8).get(21) == 13f, "adjacent latitudes");
        require(Float.isNaN(memo.daily(0, 8).get(22)), "unobserved latitude");
        require(memo.daily(0, 9).isEmpty(), "different calendar");
        memo.daily(9, 9).put(12, 14f);
        require(memo.daily(8, 9).isEmpty(), "time rewind");
        memo.monthly(0.5f).put(42, 7f);
        require(memo.monthly(Math.nextUp(0.5f)).isEmpty(), "seasonal interpolation");
        for (int i = 0; i < 512; i++) {
            memo.monthly(0).put(i, i);
            memo.daily(22, 8).put(i, i);
        }
        require(memo.monthly(0).isEmpty() && memo.daily(22, 8).isEmpty(), "cap");
        memo.monthly(0).put(23, 8f);
        memo.daily(22, 8).put(23, 12f);
        var worker = Thread.ofPlatform().start(() -> ClimateMemo.forModel(owner).monthly(0).put(23, -10f));
        worker.join();
        require(memo.monthly(0).get(23) == 8f, "thread isolation");
        var next = ClimateMemo.forModel(new Object());
        require(next.monthly(0).isEmpty() && next.daily(22, 8).isEmpty(), "another world");
    }

    public static void main(String[] args) throws InterruptedException {
        altitude();
        climate();
        System.out.println("Flight scale and climate checks passed");
    }
}
