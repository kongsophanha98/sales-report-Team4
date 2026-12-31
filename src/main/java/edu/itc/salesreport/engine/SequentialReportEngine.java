package edu.itc.salesreport.engine;

import edu.itc.salesreport.ingest.SalesDataGenerator;
import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.MonthlyReport;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Single-threaded baseline engine. */
public final class SequentialReportEngine implements ReportEngine {
    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        List<BranchSummary> branches = new ArrayList<>();
        BranchTotals chain = new BranchTotals();
        List<String> anomalies = new ArrayList<>();

        for (String branch : SalesDataGenerator.BRANCHES) {
            BranchTotals totals = new BranchTotals();
            for (Path file : DataFiles.files(month, dataDir, branch)) {
                totals.merge(DataFiles.totalsOf(file));
            }
            branches.add(totals.toSummary(branch));
            chain.merge(totals);
            if (totals.invalidRows() > 0) {
                anomalies.add(branch + ": " + totals.invalidRows() + " invalid rows");
            }
        }
        return new MonthlyReport(month, List.copyOf(branches), chain.toSummary("CHAIN"), List.copyOf(anomalies));
    }

    public static void main(String[] args) {
        YearMonth month = YearMonth.parse(args.length > 0 ? args[0] : "2026-09");
        Path dataDir = Path.of(args.length > 1 ? args[1] : "data");
        long t0 = System.nanoTime();
        MonthlyReport report = new SequentialReportEngine().generate(month, dataDir);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        for (BranchSummary b : report.branches()) {
            System.out.printf("%s revenue=%s receipts=%d%n", b.branch(), b.revenue(), b.receipts());
        }
        System.out.printf("CHAIN revenue=%s %s in %d ms%n",
                report.chain().revenue(), report.anomalies(), ms);
    }
}
