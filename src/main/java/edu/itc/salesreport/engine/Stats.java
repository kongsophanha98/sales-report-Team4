package edu.itc.salesreport.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Small summary statistics helpers for benchmark timings and latencies. */
public final class Stats {
    private Stats() {}

    public static long median(List<Long> values) {
        return percentile(values, 50);
    }

    public static long percentile(List<Long> values, double p) {
        if (values.isEmpty()) {
            return 0L;
        }
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int idx = (int) Math.ceil((p / 100.0) * sorted.size()) - 1;
        idx = Math.max(0, Math.min(idx, sorted.size() - 1));
        return sorted.get(idx);
    }
}
