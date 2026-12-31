package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.MonthlyReport;
import java.util.List;

/** Checks that a report has the same totals as the SequentialReportEngine baseline. */
public final class ReportCheck {
    private ReportCheck() {}

    public static void requireSameTotals(MonthlyReport expected, MonthlyReport actual) {
        List<BranchSummary> exp = expected.branches();
        List<BranchSummary> act = actual.branches();
        if (exp.size() != act.size()) {
            throw new AssertionError("branch count " + act.size() + " != " + exp.size());
        }
        for (int i = 0; i < exp.size(); i++) {
            requireSameBranch(exp.get(i), act.get(i));
        }
        requireSameBranch(expected.chain(), actual.chain());
    }

    private static void requireSameBranch(BranchSummary e, BranchSummary a) {
        if (!e.branch().equals(a.branch())
                || e.revenue().compareTo(a.revenue()) != 0
                || e.discounts().compareTo(a.discounts()) != 0
                || e.receipts() != a.receipts()
                || !e.revenueByCategory().equals(a.revenueByCategory())) {
            throw new AssertionError("mismatch for " + e.branch() + ": expected " + e + " but was " + a);
        }
    }
}
