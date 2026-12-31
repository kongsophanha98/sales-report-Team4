package edu.itc.salesreport.ingest;

import edu.itc.salesreport.engine.BranchTotals;
import edu.itc.salesreport.engine.DataFiles;
import java.io.BufferedReader;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Flow;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.SubmissionPublisher;
import java.util.concurrent.atomic.AtomicBoolean;

public final class FlowIngestion {
    static final int BATCH = 256;

    static void slowSave() {
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static final class ParsingSubscriber implements Flow.Subscriber<String> {
        private final int batch;
        private final List<String> rows = new ArrayList<>();
        public final BranchTotals totals = new BranchTotals();
        public final CountDownLatch done = new CountDownLatch(1);
        private Flow.Subscription subscription;
        private int left;
        private Throwable failure;

        public ParsingSubscriber(int batch) {
            if (batch < 1) throw new IllegalArgumentException("batch must be positive");
            this.batch = batch;
        }

        @Override
        public void onSubscribe(Flow.Subscription s) {
            subscription = s;
            left = batch;
            s.request(batch);
        }

        @Override
        public void onNext(String row) {
            rows.add(row);
            if (--left == 0) {
                totals.merge(BranchTotals.fromRows(rows));
                rows.clear();
                slowSave();
                left = batch;
                subscription.request(batch);
            }
        }

        @Override
        public void onError(Throwable t) {
            failure = t;
            done.countDown();
        }

        @Override
        public void onComplete() {
            totals.merge(BranchTotals.fromRows(rows));
            done.countDown();
        }
    }

    static List<Path> allFiles(YearMonth month, Path data) {
        List<Path> files = new ArrayList<>();
        for (String branch : SalesDataGenerator.BRANCHES) {
            files.addAll(DataFiles.files(month, data, branch));
        }
        return files;
    }

    public static Result withFlow(List<Path> files, int buffer, int batch) throws Exception {
        ParsingSubscriber parser = new ParsingSubscriber(batch);
        long maxBuffered = 0;
        try (SubmissionPublisher<String> reader =
                     new SubmissionPublisher<>(ForkJoinPool.commonPool(), buffer)) {
            reader.subscribe(parser);
            for (Path file : files) {
                try (BufferedReader in = Files.newBufferedReader(file)) {
                    in.readLine();
                    String row;
                    while ((row = in.readLine()) != null) {
                        maxBuffered = Math.max(maxBuffered, reader.submit(row));
                    }
                }
            }
        }
        parser.done.await();
        if (parser.failure != null) throw new IllegalStateException("Flow failed", parser.failure);
        return new Result(parser.totals, maxBuffered);
    }

    public static Result unbounded(List<Path> files) throws Exception {
        return unbounded(files, BATCH);
    }

    static Result unbounded(List<Path> files, int batch) throws Exception {
        var queue = new ConcurrentLinkedQueue<String>();
        var finished = new AtomicBoolean(false);
        var failed = new AtomicBoolean(false);
        BranchTotals totals = new BranchTotals();
        Thread consumer = Thread.ofPlatform().start(() -> {
            try {
                List<String> rows = new ArrayList<>();
                while (true) {
                    String row = queue.poll();
                    if (row == null) {
                        if (finished.get() && queue.isEmpty()) break;
                        Thread.onSpinWait();
                        continue;
                    }
                    rows.add(row);
                    if (rows.size() == batch) {
                        totals.merge(BranchTotals.fromRows(rows));
                        rows.clear();
                        slowSave();
                    }
                }
                totals.merge(BranchTotals.fromRows(rows));
            } catch (Throwable t) {
                failed.set(true);
            }
        });
        long maxBuffered = 0;
        int count = 0;
        try {
            for (Path file : files) {
                try (BufferedReader in = Files.newBufferedReader(file)) {
                    in.readLine();
                    String row;
                    while ((row = in.readLine()) != null) {
                        if (failed.get()) throw new IllegalStateException("Consumer failed");
                        queue.add(row);
                        // Queue size is sampled because ConcurrentLinkedQueue.size() is linear.
                        if (++count % 10000 == 0) {
                            maxBuffered = Math.max(maxBuffered, queue.size());
                        }
                    }
                }
            }
        } finally {
            finished.set(true);
            consumer.join();
        }
        if (failed.get()) throw new IllegalStateException("Consumer failed");
        return new Result(totals, maxBuffered);
    }

    public record Result(BranchTotals totals, long maxBuffered) { }

    static long peakHeapMb() {
        long bytes = 0;
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() == MemoryType.HEAP) bytes += pool.getPeakUsage().getUsed();
        }
        return bytes / (1024 * 1024);
    }

    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0] : "flow";
        Path data = Path.of(args.length > 1 ? args[1] : "data");
        int buffer = args.length > 2 ? Integer.parseInt(args[2]) : 256;
        int batch = args.length > 3 ? Integer.parseInt(args[3]) : BATCH;
        if (batch < 1 || buffer < 1 || !(mode.equals("flow") || mode.equals("unbounded"))) {
            throw new IllegalArgumentException("Usage: flow|unbounded [data] [buffer] [batch]");
        }
        var files = allFiles(YearMonth.of(2026, 9), data);
        long start = System.nanoTime();
        Result result = mode.equals("flow") ? withFlow(files, buffer, batch)
                : unbounded(files, batch);
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.printf("%s rows=%,d revenue=%s max buffered=%,d wall=%,d ms peak heap=%,d MB%n",
                mode, result.totals().rows(), result.totals().revenue(),
                result.maxBuffered(), ms, peakHeapMb());
    }

    private FlowIngestion() { }
}
