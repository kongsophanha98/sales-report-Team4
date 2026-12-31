# Lab-06 Task 1: Observations (Processes and Threads)

## Hardware & Environment
- **CPU:** Intel(R) Core(TM) Ultra 9 275HX
- **Cores / Logical CPUs:** 24 cores, 24 logical processors
- **RAM:** 48 GB (47.4 GiB usable)
- **OS:** Microsoft Windows 11 Home Single Language (10.0.26300)
- **JDK:** OpenJDK / Oracle Java 25.0.1 (build 25.0.1+8-LTS-27)
- **Maven:** Apache Maven 3.10.0
- **Dataset:** `data-big` (September 2026, 20,000 rows/branch/day, 90 files, 1,799,805 valid rows, chain revenue `19410288.52`)

## Comparison: `pool` vs. `virtual` (`ObserveRun`)

| Metric | `pool` mode (12 s, 41 runs) | `virtual` mode (10 s, 25 runs) |
|---|---|---|
| PID / parent PID | `19168` / `42600` | `5896` / `42600` |
| Run 1 (cold) / steady-state range | `969 ms` / `248–359 ms` | `1148 ms` / `298–527 ms` |
| `java threads` after a run (peak) | `7 (peak 31)` — pool closes after each run | `32 (peak 32)` — 24 carrier threads stay alive |
| `jcmd Thread.print` entries | `62` (see breakdown below) | `63` (no individual virtual threads shown) |
| OS threads (sampled ~3 s in) | `43` (between runs, pool closing/creating) | `67` |
| Working set memory (sampled ~3 s in) | `5,532.3 MB` | `5,650.3 MB` |
| Process CPU time (total) | `152,468 ms` (~152.5 s in ~12 s wall) | `102,250 ms` (~102.3 s in ~10 s wall) |
| Effective average CPU busy (across 24 CPUs) | ~53% (`152.5 / (12 × 24)`) | ~43% (`102.3 / (10 × 24)`) |

## Thread Breakdown in `lab06/thread-dump.txt` (`pool` mode, 62 entries)

| Kind | Count | Examples |
|---|---:|---|
| Application worker pool (**yours**) | 24 | `pool-8-thread-1` … `pool-8-thread-24` |
| `main` (**yours**) | 1 | `main` |
| Garbage collector (`GC Thread#` + `G1 *`) | 22 | `GC Thread#0`…`#17` (18), `G1 Main Marker`, `G1 Conc#0`, `G1 Refine#0`, `G1 Service` (4) |
| JIT compiler (`C1`/`C2 CompilerThread`) | 5 | `C2 CompilerThread0`, `C1 CompilerThread0`…`3` |
| Other JVM helper threads | 10 | `Reference Handler`, `Finalizer`, `Signal Dispatcher`, `Attach Listener`, `Service Thread`, `Monitor Deflation Thread`, `Notification Thread`, `Common-Cleaner`, `VM Thread`, `VM Periodic Task Thread` |
| **Total** | **62** | |

In `virtual` mode (63 entries), the 24 `pool-8-thread-*` threads are replaced by 24 `ForkJoinPool-1-worker-*` carrier threads plus 1 `VirtualThread-unblocker` thread; the other 38 threads (1 `main`, 22 GC, 5 JIT compiler, 10 JVM helpers) are the same.

## Answers

**(a) Why does the OS show more threads than "java threads"?**
`ThreadMXBean.getThreadCount()` ("java threads") counts only Java-level threads managed by the JVM's `Thread` API (`main`, our pool/carrier threads, and a few daemon Java threads such as `Reference Handler`, `Finalizer`, and `Common-Cleaner`). The OS also sees native VM-internal threads created by HotSpot that are not Java `Thread` objects—most notably the **garbage collector threads** (`GC Thread#0`…`#17`, `G1 Main Marker`, `G1 Conc#0`, `G1 Refine#0`, `G1 Service`), the **JIT compiler threads** (`C1/C2 CompilerThread*`), `VM Thread`, and `VM Periodic Task Thread`.

**(b) Which threads are yours?**
Only `main` (1 thread) and the 24 worker threads created by `PoolReportEngine` (`pool-8-thread-1` … `pool-8-thread-24`) in `pool` mode—or the virtual threads we submit (mounted onto the 24 `ForkJoinPool-1-worker-*` carrier threads) in `virtual` mode. All other threads are created and managed by the JVM itself (GC, JIT compilers, finalizer/reference handling, signal/attach listeners).

**(c) Why is "CPU time used" much larger than the wall time of the run?**
Total CPU time sums the CPU time consumed across **all** threads and **all** logical CPUs simultaneously. In `pool` mode, the process ran for about 12 seconds of wall-clock time but used **152,468 ms (152.5 s)** of CPU time (~12.7× wall time), because our 24 worker threads plus the 22 parallel **GC threads** and 5 **JIT compiler threads** executed concurrently across the 24 logical CPUs.
