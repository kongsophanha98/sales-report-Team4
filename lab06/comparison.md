# Model comparison · Task 5

## Method and environment

Two complete runs of ModelComparison used data-big (September 2026, seed 42, 90 files, 1,799,805 valid rows). Each model had one warm-up and five measured runs. Times are medians, speed-up is the sequential median divided by the model median, and CPU is the mean across measured runs. Every report was checked against the sequential totals.

These measurements were made in the current execution environment using a 2 GB maximum heap for the coordinator. The CPU reported 12 logical processors to Java. The CPU name reported by Windows was 13th Gen Intel Core i5-13420H. The JVM reported about 15.6 GiB total memory. The physical core count was not independently measured here. OS was Windows 11 build 26300 and JDK was 25+37-LTS-3491. Earlier tasks in this repository record a different 24-processor environment, so their timings should be compared qualitatively.

## Set 1

| Model | Median ms | Speed-up | Parent CPU % | Peak Java threads | Crash in one branch |
|---|---:|---:|---:|---:|---|
| Sequential | 2197 | 1.00× | 12.6 | 7 | An uncaught exception stops the report; System.exit stops the JVM. |
| Platform pool (12) | 580 | 3.79× | 66.4 | 19 | A failed task is reported through its future. System.exit stops all threads. |
| Virtual threads | 557 | 3.94× | 64.5 | 20 | A failed task fails the report through its future. System.exit stops the JVM. |
| Processes | 1892 | 1.16× | 0.1 | 20 | The failed worker exits independently; the parent must reject the incomplete report. |

## Set 2

| Model | Median ms | Speed-up | Parent CPU % | Peak Java threads | Crash in one branch |
|---|---:|---:|---:|---:|---:|---|
| Sequential | 2127 | 1.00× | 12.3 | 7 | The report stops on an uncaught exception. |
| Platform pool (12) | 534 | 3.98× | 67.8 | 19 | Task failure reaches the caller; a JVM-wide exit stops all work. |
| Virtual threads | 544 | 3.91× | 66.9 | 20 | Task failure reaches the caller; a JVM-wide exit stops all work. |
| Processes | 1838 | 1.16× | 0.2 | 20 | Other workers can finish after one worker crashes. |

## Interpretation

CpuMeter measures only the coordinator JVM. The process workers consume CPU in separate JVMs, so the parent percentage excludes most of their work. The peak thread count also covers the parent only and can include carriers left alive by the earlier virtual-thread run.

Each worker handles one branch sequentially and starts a fresh JVM for every report. Startup and just-in-time compilation add overhead, while the platform pool can use many workers in one warmed JVM. The process model buys isolation. Task 4 recorded the PNH crash while REP and BTB completed.

The pool and virtual models trade places across the two runs. Both are about four times as fast as sequential on this dataset. A bounded platform pool is the default for the CPU-heavy parsing work.
