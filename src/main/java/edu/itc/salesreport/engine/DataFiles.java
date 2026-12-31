package edu.itc.salesreport.engine;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Stream;

/** File helpers for reading daily branch CSV files. */
public final class DataFiles {
    private DataFiles() {}

    /** data/<yyyy-MM>/<branch>-*.csv in sorted order. */
    public static List<Path> files(YearMonth month, Path dataDir, String branch) {
        Path dir = dataDir.resolve(month.toString());
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        String prefix = branch + "-";
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(p -> {
                        String name = p.getFileName().toString();
                        return name.startsWith(prefix) && name.endsWith(".csv");
                    })
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads one CSV file (skipping the header row) into a BranchTotals. */
    public static BranchTotals totalsOf(Path file) {
        try {
            List<String> lines = Files.readAllLines(file);
            if (lines.size() <= 1) {
                return new BranchTotals();
            }
            return BranchTotals.fromRows(lines.subList(1, lines.size()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
