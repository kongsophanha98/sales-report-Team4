package edu.itc.salesreport.engine;

import edu.itc.salesreport.ingest.CsvTransactionParser;
import edu.itc.salesreport.ingest.InvalidRowException;
import edu.itc.salesreport.ingest.TransactionParser;
import edu.itc.salesreport.model.MonthlyReport;
import edu.itc.salesreport.model.SaleTransaction;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Producer-consumer report engine using our custom BoundedBuffer (or ConditionBuffer)
 * with poison pills to signal worker termination.
 */
public final class ProducerConsumerReportEngine implements ReportEngine {
    private static final WorkItem POISON = new WorkItem(null, null, -1);

    private record WorkItem(String fileName, String line, int lineNumber) {}

    private final TransactionParser parser = new CsvTransactionParser();
    private final int consumers;
    private final int queueCapacity;
    private final boolean useConditionBuffer;

    public ProducerConsumerReportEngine(int consumers, int queueCapacity) {
        this(consumers, queueCapacity, false);
    }

    public ProducerConsumerReportEngine(int consumers, int queueCapacity, boolean useConditionBuffer) {
        this.consumers = consumers;
        this.queueCapacity = queueCapacity;
        this.useConditionBuffer = useConditionBuffer;
    }

    @Override
    public MonthlyReport generate(YearMonth month, Path dataDir) {
        List<Path> files = MonthFiles.files(month, dataDir);
        BoundedBuffer<WorkItem> boundedBuffer = useConditionBuffer ? null : new BoundedBuffer<>(queueCapacity);
        ConditionBuffer<WorkItem> conditionBuffer = useConditionBuffer ? new ConditionBuffer<>(queueCapacity) : null;
        ConcurrentLinkedQueue<String> invalidRows = new ConcurrentLinkedQueue<>();

        var workerMaps = new java.util.ArrayList(consumers);
        List<Thread> workerThreads = new ArrayList<>(consumers);

        for (int c = 0; c < consumers; c++) {
            Map<String, BranchAccumulator> localBranches = new TreeMap<>();
            workerMaps.add(localBranches);
            Thread worker = Thread.ofPlatform().start(() -> {
                try {
                    while (true) {
                        WorkItem item = useConditionBuffer ? conditionBuffer.take() : boundedBuffer.take();
                        if (item == POISON) {
                            break;
                        }
                        try {
                            SaleTransaction tx = parser.parse(item.line());
                            localBranches.computeIfAbsent(tx.branch(), b -> new BranchAccumulator())
                                    .add(tx);
                        } catch (InvalidRowException e) {
                            invalidRows.add("invalid row " + item.fileName() + ":" + item.lineNumber());
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            workerThreads.add(worker);
        }

        try {
            for (Path file : files) {
                String name = file.getFileName().toString();
                List<String> lines = MonthFiles.readLines(file);
                for (int i = 1; i < lines.size(); i++) {
                    WorkItem item = new WorkItem(name, lines.get(i), i + 1);
                    if (useConditionBuffer) {
                        conditionBuffer.put(item);
                    } else {
                        boundedBuffer.put(item);
                    }
                }
            }
            for (int c = 0; c < consumers; c++) {
                if (useConditionBuffer) {
                    conditionBuffer.put(POISON);
                } else {
                    boundedBuffer.put(POISON);
                }
            }
            for (Thread worker : workerThreads) {
                worker.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while generating report", e);
        }

        Map<String, BranchAccumulator> merged = new TreeMap<>();
        for (Object obj : workerMaps) {
            @SuppressWarnings("unchecked") var local = (Map<String, BranchAccumulator>) obj; local.forEach((branch, acc) ->
                    merged.computeIfAbsent(branch, b -> new BranchAccumulator()).merge(acc));
        }

        List<String> sortedInvalid = invalidRows.stream().sorted().toList();
        return ReportAssembler.assemble(month, merged, sortedInvalid);
    }
}