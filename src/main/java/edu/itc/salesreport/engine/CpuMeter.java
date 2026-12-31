package edu.itc.salesreport.engine;

import com.sun.management.OperatingSystemMXBean;
import java.lang.management.ManagementFactory;

/** Measures CPU utilisation of the current JVM across all logical CPUs. */
public final class CpuMeter {
    private static final OperatingSystemMXBean OS =
            (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    private static final int CPUS = Runtime.getRuntime().availableProcessors();

    private final long startWallNs;
    private final long startCpuNs;

    private CpuMeter(long startWallNs, long startCpuNs) {
        this.startWallNs = startWallNs;
        this.startCpuNs = startCpuNs;
    }

    public static CpuMeter start() {
        return new CpuMeter(System.nanoTime(), OS.getProcessCpuTime());
    }

    /** Fraction in [0.0, 1.0+] of total logical CPU capacity used since start(). */
    public double utilisation() {
        long wallNs = Math.max(1L, System.nanoTime() - startWallNs);
        long cpuNs = Math.max(0L, OS.getProcessCpuTime() - startCpuNs);
        return (double) cpuNs / (wallNs * CPUS);
    }
}
