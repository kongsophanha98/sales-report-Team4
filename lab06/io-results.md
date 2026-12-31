# Lab-06 Task 2: Waiting Work (Platform Pool vs. Virtual Threads)

## Method
- Each configuration runs in a **fresh JVM**.
- **1 warm-up run** (`run 0`), then **5 measured runs**; reported wall time is the **median** of the 5 measured runs.
- Latency is measured from **task submission time** (`submitted = System.nanoTime()`), inside each task, across all 900 pages × 5 measured runs (4,500 samples).
- Every task returns its own private `BranchTotals` (no shared mutable state); the main thread merges them and checks the total chain revenue against `SequentialReportEngine` (`4848903.39`).
- The full 5-configuration set was run **twice** to confirm repeatability.

## Hardware & Environment
- **CPU:** Intel(R) Core(TM) Ultra 9 275HX (24 cores, 24 logical processors)
- **RAM:** 48 GB (47.4 GiB usable)
- **OS:** Microsoft Windows 11 Home Single Language (10.0.26300)
- **JDK:** Java 25.0.1 (build 25.0.1+8-LTS-27)
- **Dataset:** `data/` (September 2026, 5,000 rows/branch/day, 90 files = 900 pages of 500 rows, 20 ms simulated storage latency per page)

## Results

### Set 1
| Mode | Pages | Median (ms) | Throughput (pages/s) | Latency p50 (ms) | Latency p95 (ms) | CPU (%) |
|---|---:|---:|---:|---:|---:|---:|
| `pool-4` | 900 | 5153 | 175 | 2575 | 4887 | 1.4 |
| `pool-16` | 900 | 1294 | 696 | 655 | 1232 | 5.1 |
| `pool-64` | 900 | 335 | 2687 | 175 | 317 | 16.4 |
| `pool-256` | 900 | 124 | 7258 | 72 | 153 | 59.6 |
| `virtual` | 900 | 113 | 7965 | 67 | 111 | 54.2 |

### Set 2
| Mode | Pages | Median (ms) | Throughput (pages/s) | Latency p50 (ms) | Latency p95 (ms) | CPU (%) |
|---|---:|---:|---:|---:|---:|---:|
| `pool-4` | 900 | 5136 | 175 | 2574 | 4885 | 1.5 |
| `pool-16` | 900 | 1301 | 692 | 658 | 1235 | 4.9 |
| `pool-64` | 900 | 333 | 2703 | 177 | 319 | 16.7 |
| `pool-256` | 900 | 119 | 7563 | 68 | 144 | 61.8 |
| `virtual` | 900 | 111 | 8108 | 65 | 108 | 52.9 |

Set 1 and Set 2 agree within ~1–4% across every configuration, confirming clean, repeatable measurements.

## Throughput Chart (Set 1, thousands of pages/s)

```mermaid
xychart-beta
    title "Waiting work: throughput (1,000 pages/s)"
    x-axis ["pool-4", "pool-16", "pool-64", "pool-256", "virtual"]
    y-axis "1,000 pages/s" 0 --> 9
    bar [0.18, 0.70, 2.69, 7.26, 7.97]
```

## Pool-4 Arithmetic Check
- `900 pages / 4 threads = 225 pages per thread`
- From Set 1 median (`5153 ms`): `W = 5153 ms / 225 = 22.9 ms` per page
- Maximum throughput: `4 / 0.0229 s ≈ 174.7 pages/s`, which matches the measured **175 pages/s** (Set 2: `5136 / 225 = 22.8 ms`, `4 / 0.0228 s ≈ 175.4 pages/s`).
- **Why is `W` a bit more than 20 ms?** Each task spends ~20 ms sleeping in `SlowStorage.readPage`, plus about **2.9 ms** for reading the file lines, parsing and aggregating 500 CSV rows in `BranchTotals.fromRows`, and OS timer/scheduler wake-up overhead.

## Answers

**Why is the CPU utilisation so low for `pool-4`?**
With only 4 worker threads, at most 4 pages can be in flight at once. Each page spends ~20 ms (~87% of its lifetime) blocked waiting in `Thread.sleep` and only ~2–3 ms using the CPU, so 4 threads keep well under 1 of the 24 logical CPUs busy—resulting in just **1.4–1.5%** total CPU utilisation while the other ~98.5% of CPU capacity sits idle.

**Why does `virtual` need far fewer platform threads than `pool-256` to be faster?**
Virtual threads are lightweight and managed by the JVM rather than mapped 1:1 to OS threads. When a virtual thread hits the blocking sleep/I/O in `SlowStorage.readPage`, the JVM **unmounts** it from its carrier thread (one of only 24 `ForkJoinPool` platform threads) and immediately runs another ready virtual thread. That lets all 900 pages wait concurrently with minimal memory and OS context-switching overhead, beating `pool-256` on both median wall time (`111–113 ms` vs. `119–124 ms`) and tail latency (`p95 = 108–111 ms` vs. `144–153 ms`) while using slightly less CPU (`52.9–54.2%` vs. `59.6–61.8%`).
