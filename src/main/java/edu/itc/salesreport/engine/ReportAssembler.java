package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.MonthlyReport;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Turns per-branch accumulators and invalid-row notes into a MonthlyReport. */
public final class ReportAssembler {
    private ReportAssembler() {}

    public static MonthlyReport assemble(
            YearMonth month,
            Map<String, BranchAccumulator> byBranch,
            List<String> invalidRows) {
        Map<String, BranchAccumulator> sorted = new TreeMap<>(byBranch);
        List<BranchSummary> branches = new ArrayList<>(sorted.size());
        BranchAccumulator chain = new BranchAccumulator();
        List<String> anomalies = new ArrayList<>(invalidRows);

        for (Map.Entry<String, BranchAccumulator> e : sorted.entrySet()) {
            String branch = e.getKey();
            BranchAccumulator acc = e.getValue();
            branches.add(acc.toSummary(branch));
            chain.merge(acc);
            anomalies.addAll(acc.dailyAnomalies(branch));
        }

        return new MonthlyReport(
                month,
                List.copyOf(branches),
                chain.toSummary("CHAIN"),
                List.copyOf(anomalies));
    }
}
