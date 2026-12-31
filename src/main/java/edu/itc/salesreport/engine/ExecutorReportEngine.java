package edu.itc.salesreport.engine;

import edu.itc.salesreport.ingest.SalesDataGenerator;
import edu.itc.salesreport.model.BranchSummary;
import edu.itc.salesreport.model.MonthlyReport;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.function.Supplier;

/** Runs one task per file on the supplied ExecutorService and merges partial results. */
public final class ExecutorReportEngine implements ReportEngine {
    private final Supplier<ExecutorService> executorFactory;

    public ExecutorReportEngine(Supplier<ExecutorService> executorFactory) {
        this.executorFactory = executorFactory;
    }

    private record FileTotals(String branch, BranchTotals totals) {}

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        List<Future<FileTotals>> futures = new ArrayList<>();
        try (ExecutorService executor = executorFactory.get()) {
            for (String branch : SalesDataGenerator.BRANCHES) {
                for (Path file : DataFiles.files(month, dataDir, branch)) {
                    futures.add(executor.submit(() -> new FileTotals(branch, DataFiles.totalsOf(file))));
                }
            }
        }
        Map<String, BranchTotals> byBranch = new LinkedHashMap<>();
        for (String branch : SalesDataGenerator.BRANCHES) {
            byBranch.put(branch, new BranchTotals());
        }
        try {
            for (Future<FileTotals> f : futures) {
                FileTotals ft = f.get();
                byBranch.get(ft.branch()).merge(ft.totals());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(e.getCause());
        }
        List<BranchSummary> branches = new ArrayList<>();
        BranchTotals chain = new BranchTotals();
        List<String> anomalies = new ArrayList<>();
        for (Map.Entry<String, BranchTotals> e : byBranch.entrySet()) {
            BranchTotals t = e.getValue();
            branches.add(t.toSummary(e.getKey()));
            chain.merge(t);
            if (t.invalidRows() > 0) {
                anomalies.add(e.getKey() + ": " + t.invalidRows() + " invalid rows");
            }
        }
        return new MonthlyReport(month, List.copyOf(branches), chain.toSummary("CHAIN"), List.copyOf(anomalies));
    }
}
