package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.SaleTransaction;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/** BROKEN on purpose: correct with one thread, wrong with many. */
public final class UnsafeRunningTotals implements RunningTotals {
    private long rows;
    private BigDecimal revenue = BigDecimal.ZERO;
    private final Map<String, BigDecimal> byCategory = new HashMap<>();

    @Override
    public void add(SaleTransaction t) {
        BigDecimal r = t.revenue();
        rows++;
        revenue = revenue.add(r);
        BigDecimal old = byCategory.getOrDefault(t.category(),
                BigDecimal.ZERO);
        byCategory.put(t.category(), old.add(r));
    }

    @Override
    public long rows() {
        return rows;
    }

    @Override
    public BigDecimal revenue() {
        return revenue;
    }

    @Override
    public Map<String, BigDecimal> revenueByCategory() {
        return Map.copyOf(byCategory);
    }
}