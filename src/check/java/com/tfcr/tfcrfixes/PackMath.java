package com.tfcr.tfcrfixes;

import java.io.IOException;
import java.nio.file.Files;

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

    private static void coasts() {
        int x = 31411, z = -14807;
        var ocean = com.tfcr.tfcrfixes.arrival.ShoreSearch.order(x, z, (a, b) -> false);
        var missing = com.tfcr.tfcrfixes.arrival.ShoreSearch.order(x, z, null);
        require(ocean.equals(missing) && ocean.size() == 17, "island fallback and ticket cap");
        for (int base : new int[] {x, -x, 0, -1}) {
            int west = base & ~15, north = (z & ~15) + 48;
            int[] cost = {0};
            var list = com.tfcr.tfcrfixes.arrival.ShoreSearch.order(base, z, (a, b) -> {
                cost[0]++;
                return a >= west && a < west + 16 && b >= north && b < north + 16;
            });
            require(cost[0] <= 1760, "bounded map probes");
            require(list.size() == 17 && list.stream().distinct().count() == 17, "unique chunk tickets");
            require(list.getFirst().x() == 0 && list.getFirst().z() == 0, "check waypoint first");
            require(list.get(1).x() == 0 && list.get(1).z() == 3, "island between old probes");
        }
    }

    private static void holdingHeaders() throws IOException {
        var dir = Files.createTempDirectory("tfcr-holding-header-");
        var file = dir.resolve("r.-2.1.slvlr");
        try {
            require(!SableHoldingRegions.empty(dir), "unexpected directory");
            require(SableHoldingRegions.empty(file) && Files.notExists(file), "read must not create a file");
            for (int size : new int[] {0, 1, 4095, 4096, 4097, 8192}) {
                Files.write(file, new byte[size]);
                require(SableHoldingRegions.empty(file) == (size == 4096), "length " + size);
            }
            for (int offset : new int[] {0, 3, 2048, 4095}) {
                var bytes = new byte[4096];
                bytes[offset] = 1;
                Files.write(file, bytes);
                require(!SableHoldingRegions.empty(file), "span at " + offset);
                require(java.util.Arrays.equals(bytes, Files.readAllBytes(file)), "file changed");
            }
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }

    public static void main(String[] args) throws InterruptedException, IOException {
        holdingHeaders();
        altitude();
        climate();
        coasts();
        System.out.println("Holding headers, flight scale, climate and coastal route checks passed");
    }
}
