package edu.itc.salesreport.engine;

import edu.itc.salesreport.model.MonthlyReport;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.concurrent.Executors;

/** Platform-thread pool engine: one task per file, partial results merged after all futures. */
public final class PoolReportEngine implements ReportEngine {
    private final int threads;

    public PoolReportEngine(int threads) {
        this.threads = threads;
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        return new ExecutorReportEngine(() -> Executors.newFixedThreadPool(threads))
                .generate(month, dataDir);
    }
}
