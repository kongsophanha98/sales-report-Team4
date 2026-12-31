# Lab-06 Task 3: Computing Work (Pool Size)

## Method
- Each pool size runs **1 warm-up run** (`run 0`) + **5 measured runs**; reported time is the **median** of the 5 measured runs, and CPU % is the mean of `CpuMeter.utilisation()` across those 5 runs (relative to all 24 logical CPUs).
- Every run is verified against `SequentialReportEngine` using `ReportCheck.requireSameTotals(expected, report)`.
- The full benchmark was run **twice** to separate real trends from run-to-run noise.

## Hardware & Environment
- **CPU:** Intel(R) Core(TM) Ultra 9 275HX (24 cores, 24 logical processors)
- **RAM:** 48 GB (47.4 GiB usable)
- **OS:** Microsoft Windows 11 Home Single Language (10.0.26300)
- **JDK:** Java 25.0.1 (build 25.0.1+8-LTS-27)
- **Dataset:** `data-big/` (September 2026, 90 files × 20,000 rows/day = 1,799,805 valid rows, cached in OS memory after warm-up)

## Results

### Set 1
| Engine | Median (ms) | Speed-up vs. `pool-1` | CPU (%) |
|---|---:|---:|---:|
| `pool-1` | 1302 | 1.00× | 5.6 |
| `pool-2` | 689 | 1.89× | 10.0 |
| `pool-4` | 451 | 2.89× | 18.1 |
| `pool-8` | 371 | 3.51× | 27.7 |
| `pool-24` | 277 | 4.70× | 49.2 |
| `pool-48` | 280 | 4.65× | 50.5 |
| `pool-192` | 263 | 4.95× | 51.2 |
| `virtual` | 289 | 4.51× | 51.0 |

### Set 2
| Engine | Median (ms) | Speed-up vs. `pool-1` | CPU (%) |
|---|---:|---:|---:|
| `pool-1` | 1540 | 1.00× | 5.4 |
| `pool-2` | 827 | 1.86× | 9.7 |
| `pool-4` | 486 | 3.17× | 17.5 |
| `pool-8` | 320 | 4.81× | 26.8 |
| `pool-24` | 263 | 5.86× | 51.5 |
| `pool-48` | 263 | 5.86× | 53.6 |
| `pool-192` | 291 | 5.29× | 51.8 |
| `virtual` | 256 | 6.02× | 54.5 |

## Speed-up Chart (Set 1, measured bars vs. ideal line)

```mermaid
xychart-beta
    title "Computing work: speed-up vs. ideal (24 cores)"
    x-axis ["pool-1", "pool-2", "pool-4", "pool-8", "pool-24", "pool-48", "pool-192", "virtual"]
    y-axis "Speed-up (x)" 0 --> 25
    bar [1.00, 1.89, 2.89, 3.51, 4.70, 4.65, 4.95, 4.51]
    line [1, 2, 4, 8, 24, 24, 24, 24]
```

## Answers

**(a) From which pool size does the speed-up stop growing?**
Speed-up grows quickly from `pool-1` to `pool-8` (`1.00× → 3.51×` in Set 1, `1.00× → 4.81×` in Set 2), gains a bit more up to `pool-24` (`277 ms / 4.70×` in Set 1, `263 ms / 5.86×` in Set 2), and then **plateaus at `pool-24`**. Going to `pool-48` (`280 ms` / `263 ms`) or `pool-192` (`263 ms` / `291 ms`) gives no meaningful or consistent improvement—the small swings are within run-to-run noise.

**(b) Why is it far below the ideal (24×), even though the CPU is ~50% busy?**
1. **Sequential portion (Amdahl's law):** Listing the 90 files, submitting futures, merging all 90 `BranchTotals` into 3 branches and `CHAIN`, and sorting top products all run sequentially on `main`.
2. **Garbage collection overhead:** Even `pool-1` uses **5.4–5.6%** of 24 CPUs (~1.3 logical CPUs), showing that parallel G1 GC threads already run alongside our worker thread to reclaim temporary CSV `String`, `split()`, and `BigDecimal` allocations. With 24+ threads allocating simultaneously, GC pauses and memory bandwidth pressure increase sharply.
3. **Shared memory / cache / I/O bandwidth:** Reading 138 MB of CSV files and parsing 1.8 million rows saturates RAM bandwidth and L3 cache across cores long before all 24 cores can stay compute-bound.

**(c) Do virtual threads help here? Why or why not?**
No—virtual threads perform about the same as `pool-24` (`289 ms / 4.51×` in Set 1, `256 ms / 6.02×` in Set 2, ~51–55% CPU). Because the workload is CPU- and memory-bound rather than waiting on slow I/O, virtual threads rarely unmount; they simply execute on the same 24 `ForkJoinPool` carrier threads as `pool-24`.

## Choice
For computing work on our machine we choose a pool of **24 threads** (`Runtime.getRuntime().availableProcessors()`), because speed-up plateaus at `pool-24` (`263–277 ms`, `4.70–5.86×`), while larger pools (`pool-48`, `pool-192`) add thread-creation and scheduling overhead without consistently reducing wall time.
