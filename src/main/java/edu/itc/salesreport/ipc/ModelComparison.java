package edu.itc.salesreport.ipc;

import edu.itc.salesreport.engine.CpuMeter;
import edu.itc.salesreport.engine.ExecutorReportEngine;
import edu.itc.salesreport.engine.PoolReportEngine;
import edu.itc.salesreport.engine.ReportCheck;
import edu.itc.salesreport.engine.ReportEngine;
import edu.itc.salesreport.engine.SequentialReportEngine;
import edu.itc.salesreport.engine.Stats;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.concurrent.Executors;

public final class ModelComparison {
    public static void main(String[] args) {
        Path data = Path.of(args.length > 0 ? args[0] : "data-big");
        YearMonth month = YearMonth.of(2026, 9);
        int cores = Runtime.getRuntime().availableProcessors();
        var engines = new LinkedHashMap<String, ReportEngine>();
        engines.put("sequential", new SequentialReportEngine());
        engines.put("pool-" + cores, new PoolReportEngine(cores));
        engines.put("virtual", new ExecutorReportEngine(
                Executors::newVirtualThreadPerTaskExecutor));
        engines.put("process", new ProcessReportEngine());
        var expected = new SequentialReportEngine().generate(month, data);
        var threads = ManagementFactory.getThreadMXBean();
        System.out.println("model        median ms  speed-up  cpu %  peak threads");
        long sequentialMs = 0;
        for (var entry : engines.entrySet()) {
            threads.resetPeakThreadCount();
            var times = new ArrayList<Long>();
            double cpu = 0;
            for (int run = 0; run <= 5; run++) {
                CpuMeter meter = CpuMeter.start();
                long start = System.nanoTime();
                var report = entry.getValue().generate(month, data);
                long ms = (System.nanoTime() - start) / 1_000_000;
                ReportCheck.requireSameTotals(expected, report);
                if (run > 0) {
                    times.add(ms);
                    cpu += meter.utilisation() / 5;
                }
            }
            long median = Stats.median(times);
            if (sequentialMs == 0) sequentialMs = median;
            System.out.printf("%-12s %9d %8.2fx %6.1f %13d%n",
                    entry.getKey(), median, (double) sequentialMs / median,
                    cpu * 100, threads.getPeakThreadCount());
        }
    }
}
