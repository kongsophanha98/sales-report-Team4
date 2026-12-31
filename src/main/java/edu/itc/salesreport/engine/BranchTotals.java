package edu.itc.salesreport.engine;

import edu.itc.salesreport.ingest.CsvTransactionParser;
import edu.itc.salesreport.ingest.InvalidRowException;
import edu.itc.salesreport.ingest.TransactionParser;
import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.PaymentMethod;
import edu.itc.salesreport.model.ProductTotal;
import edu.itc.salesreport.model.SaleTransaction;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Per-branch mutable totals (not thread-safe: one instance per task). */
public final class BranchTotals {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    private static final TransactionParser PARSER = new CsvTransactionParser();

    private long rows;
    private int invalidRows;
    private BigDecimal revenue = ZERO;
    private BigDecimal discounts = ZERO;
    private final Set<String> receipts = new HashSet<>();
    private final Map<String, BigDecimal> byCategory = new TreeMap<>();
    private final Map<PaymentMethod, BigDecimal> byPayment = new EnumMap<>(PaymentMethod.class);
    private final Map<String, ProductTotal> byProduct = new HashMap<>();

    public void add(SaleTransaction t) {
        BigDecimal rev = t.revenue();
        rows++;
        revenue = revenue.add(rev);
        discounts = discounts.add(t.discount());
        receipts.add(t.receiptNo());
        byCategory.merge(t.category(), rev, BigDecimal::add);
        byPayment.merge(t.paymentMethod(), rev, BigDecimal::add);
        byProduct.merge(
                t.sku(),
                new ProductTotal(t.sku(), t.productName(), rev),
                (a, b) -> new ProductTotal(a.sku(), a.productName(), a.revenue().add(b.revenue())));
    }

    public void addInvalid() {
        invalidRows++;
    }

    public BranchTotals merge(BranchTotals other) {
        rows += other.rows;
        invalidRows += other.invalidRows;
        revenue = revenue.add(other.revenue);
        discounts = discounts.add(other.discounts);
        receipts.addAll(other.receipts);
        other.byCategory.forEach((k, v) -> byCategory.merge(k, v, BigDecimal::add));
        other.byPayment.forEach((k, v) -> byPayment.merge(k, v, BigDecimal::add));
        other.byProduct.forEach((k, v) -> byProduct.merge(
                k,
                v,
                (a, b) -> new ProductTotal(a.sku(), a.productName(), a.revenue().add(b.revenue()))));
        return this;
    }

    public static BranchTotals fromRows(List<String> lines) {
        BranchTotals totals = new BranchTotals();
        for (String line : lines) {
            try {
                totals.add(PARSER.parse(line));
            } catch (InvalidRowException e) {
                totals.addInvalid();
            }
        }
        return totals;
    }

    public long rows() {
        return rows;
    }

    public int invalidRows() {
        return invalidRows;
    }

    public BigDecimal revenue() {
        return revenue;
    }

    public BranchSummary toSummary(String branch) {
        List<ProductTotal> topProducts = byProduct.values().stream()
                .sorted(Comparator.comparing(ProductTotal::revenue).reversed()
                        .thenComparing(ProductTotal::sku))
                .limit(10)
                .toList();
        return new BranchSummary(
                branch,
                revenue,
                discounts,
                receipts.size(),
                Map.copyOf(byCategory),
                topProducts,
                Map.copyOf(byPayment));
    }
}
