package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.PaymentMethod;
import edu.itc.salesreport.model.ProductTotal;
import edu.itc.salesreport.model.SaleTransaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Per-branch mutable totals (not thread-safe).
 * Used directly per task in PoolReportEngine and wrapped by SharedBranchTotals in Lab-05.
 */
public final class BranchAccumulator {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private BigDecimal revenue = ZERO;
    private BigDecimal discounts = ZERO;
    private final Set<String> receipts = new HashSet<>();
    private final Map<String, BigDecimal> byCategory = new TreeMap<>();
    private final Map<PaymentMethod, BigDecimal> byPayment = new EnumMap<>(PaymentMethod.class);
    private final Map<String, ProductTotal> byProduct = new HashMap<>();
    private final Map<LocalDate, BigDecimal> byDate = new TreeMap<>();

    public void add(SaleTransaction t) {
        BigDecimal rev = t.revenue();
        revenue = revenue.add(rev);
        discounts = discounts.add(t.discount());
        receipts.add(t.receiptNo());
        byCategory.merge(t.category(), rev, BigDecimal::add);
        byPayment.merge(t.paymentMethod(), rev, BigDecimal::add);
        byProduct.merge(
                t.sku(),
                new ProductTotal(t.sku(), t.productName(), rev),
                (a, b) -> new ProductTotal(a.sku(), a.productName(), a.revenue().add(b.revenue())));
        byDate.merge(t.date(), rev, BigDecimal::add);
    }

    public BranchAccumulator merge(BranchAccumulator other) {
        revenue = revenue.add(other.revenue);
        discounts = discounts.add(other.discounts);
        receipts.addAll(other.receipts);
        other.byCategory.forEach((k, v) -> byCategory.merge(k, v, BigDecimal::add));
        other.byPayment.forEach((k, v) -> byPayment.merge(k, v, BigDecimal::add));
        other.byProduct.forEach((k, v) -> byProduct.merge(
                k,
                v,
                (a, b) -> new ProductTotal(a.sku(), a.productName(), a.revenue().add(b.revenue()))));
        other.byDate.forEach((k, v) -> byDate.merge(k, v, BigDecimal::add));
        return this;
    }

    public BranchSummary toSummary(String branch) {
        int receiptCount = receipts.size();
        BigDecimal averageBasket = receiptCount == 0
                ? ZERO
                : revenue.divide(BigDecimal.valueOf(receiptCount), 2, RoundingMode.HALF_UP);
        List<ProductTotal> topProducts = byProduct.values().stream()
                .sorted(Comparator.comparing(ProductTotal::revenue).reversed()
                        .thenComparing(ProductTotal::sku))
                .limit(10)
                .toList();
        return new BranchSummary(
                branch,
                revenue,
                discounts,
                receiptCount,
                averageBasket,
                Map.copyOf(byCategory),
                Map.copyOf(byPayment),
                topProducts);
    }

    public List<String> dailyAnomalies(String branch) {
        if (byDate.size() < 2) {
            return List.of();
        }
        double sum = 0.0;
        for (BigDecimal v : byDate.values()) {
            sum += v.doubleValue();
        }
        double mean = sum / byDate.size();
        double sq = 0.0;
        for (BigDecimal v : byDate.values()) {
            double diff = v.doubleValue() - mean;
            sq += diff * diff;
        }
        double stdDev = Math.sqrt(sq / byDate.size());
        if (stdDev == 0.0) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<LocalDate, BigDecimal> e : byDate.entrySet()) {
            if (Math.abs(e.getValue().doubleValue() - mean) > 3.0 * stdDev) {
                out.add("anomaly " + branch + " " + e.getKey() + ": " + e.getValue());
            }
        }
        return out;
    }
}
