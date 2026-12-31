package edu.itc.salesreport.ingest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import edu.itc.salesreport.engine.SequentialReportEngine;
import java.nio.file.Path;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FlowIngestionTest {
    @TempDir
    Path data;

    @Test
    void flowMatchesSequentialWithBoundedBuffer() throws Exception {
        var month = YearMonth.of(2026, 9);
        new SalesDataGenerator().generate(month, 300, 42L, data);
        var expected = new SequentialReportEngine().generate(month, data);
        var result = FlowIngestion.withFlow(FlowIngestion.allFiles(month, data), 32, 8);
        assertEquals(expected.chain().revenue(), result.totals().revenue());
        assertTrue(result.maxBuffered() <= 40);
    }
}
