package com.tfcr.tfcrfixes;

import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import java.lang.ref.WeakReference;

/** Cache each solar term only for the same model, time inputs and exact latitude.
 * No level reference or per-chunk temperatures survive a sample. */
public final class ClimateMemo {
    private static final ThreadLocal<ClimateMemo> LOCAL = ThreadLocal.withInitial(ClimateMemo::new);
    private WeakReference<Object> model = new WeakReference<>(null);
    private long tick;
    private long monthLength;
    private int monthFactor;
    private final Int2FloatOpenHashMap daily = new Int2FloatOpenHashMap(64);
    private final Int2FloatOpenHashMap monthly = new Int2FloatOpenHashMap(64);

    private ClimateMemo() {
        daily.defaultReturnValue(Float.NaN);
        monthly.defaultReturnValue(Float.NaN);
    }

    public static ClimateMemo forModel(Object owner) {
        ClimateMemo memo = LOCAL.get();
        if (!memo.model.refersTo(owner)) {
            memo.model = new WeakReference<>(owner);
            memo.daily.clear();
            memo.monthly.clear();
        }
        return memo;
    }

    public Int2FloatOpenHashMap daily(long time, long days) {
        if (tick != time || monthLength != days || daily.size() >= 512) {
            tick = time;
            monthLength = days;
            daily.clear();
        }
        return daily;
    }

    public Int2FloatOpenHashMap monthly(float factor) {
        int key = Float.floatToIntBits(factor);
        if (monthFactor != key || monthly.size() >= 512) {
            monthFactor = key;
            monthly.clear();
        }
        return monthly;
    }
}
