package edu.itc.salesreport.engine;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/** Simulates slow remote branch storage by sleeping per 500-row page read. */
public final class SlowStorage {
    public static final int PAGE_SIZE = 500;
    private final Duration latency;

    public SlowStorage(Duration latency) {
        this.latency = latency;
    }

    public int pageCount(Path file) {
        try {
            long dataLines = Math.max(0L, Files.readAllLines(file).size() - 1L);
            return (int) ((dataLines + PAGE_SIZE - 1) / PAGE_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public List<String> readPage(Path file, int pageNumber) {
        try {
            Thread.sleep(latency);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while reading " + file, e);
        }
        try {
            List<String> lines = Files.readAllLines(file);
            int from = 1 + pageNumber * PAGE_SIZE;
            int to = Math.min(lines.size(), from + PAGE_SIZE);
            if (from >= to) {
                return List.of();
            }
            return List.copyOf(lines.subList(from, to));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
