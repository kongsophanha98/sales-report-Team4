# Lab-05: Threads Communication and Synchronization

## Deliverables & Files
| Path | Task | Purpose |
|------|------|---------|
| `src/main/java/edu/itc/salesreport/engine/MonthFiles.java` | Setup | Lists and reads monthly CSV files |
| `src/main/java/edu/itc/salesreport/engine/ReportAssembler.java` | Setup | Assembles `BranchAccumulator` maps into a `MonthlyReport` |
| `src/main/java/edu/itc/salesreport/engine/RunningTotals.java` | Task 1 | Interface for chain-wide running totals |
| `src/main/java/edu/itc/salesreport/engine/UnsafeRunningTotals.java` | Task 1 | Unsynchronized implementation demonstrating lost updates |
| `src/main/java/edu/itc/salesreport/engine/LostUpdateExperiment.java` | Tasks 1–3 | Runs concurrent implementations against a 1-thread baseline |
| `src/main/java/edu/itc/salesreport/engine/SynchronizedRunningTotals.java` | Task 2 | Thread-safe totals guarded by `this` |
| `src/main/java/edu/itc/salesreport/engine/AtomicRunningTotals.java` | Task 3 | Lock-free totals using `LongAdder`, `AtomicReference`, and `ConcurrentHashMap` |
| `src/main/java/edu/itc/salesreport/engine/TotalsTiming.java` | Task 3 | Benchmarks `sync` vs. `atomic` across 1, 2, 4, and 8 threads |
| `src/main/java/edu/itc/salesreport/engine/SharedBranchTotals.java` | Task 4 | Synchronized wrapper around `BranchAccumulator` |
| `src/main/java/edu/itc/salesreport/engine/SharedTotalsReportEngine.java` | Task 4 | Shared-totals engine using `CountDownLatch` and `Semaphore` |
| `src/main/java/edu/itc/salesreport/engine/EngineTiming.java` | Task 4 | Benchmarks sequential, pool, and shared-totals engines |
| `src/main/java/edu/itc/salesreport/engine/BranchLedger.java` | Task 5 | Thread-safe branch revenue ledger |
| `src/main/java/edu/itc/salesreport/engine/RevenueCorrections.java` | Task 5 | Transfers revenue between branches using global lock ordering |
| `src/main/java/edu/itc/salesreport/engine/DeadlockDemo.java` | Task 5 | Demonstrates deadlock vs. ordered locking |
| `src/main/java/edu/itc/salesreport/engine/BoundedBuffer.java` | Challenge | Blocking queue implemented with `synchronized`, `wait()`, and `notifyAll()` |
| `src/main/java/edu/itc/salesreport/engine/ConditionBuffer.java` | Challenge | Blocking queue implemented with `ReentrantLock` and two `Condition` queues |
| `src/main/java/edu/itc/salesreport/engine/ProducerConsumerReportEngine.java` | Challenge | Producer-consumer report engine backed by `BoundedBuffer` / `ConditionBuffer` |
| `lab05/lost-update.md` | Task 1 | Lost update results, T1/T2 timeline, and explanation |
| `lab05/fixes.md` | Tasks 2–3 | Lock/volatile experiments, `merge` analysis, and timings |
| `lab05/engine.md` | Task 4 | Stress test failure output, engine timings, and sharing analysis |
| `lab05/deadlock-dump.txt` | Task 5 | `jcmd Thread.print` output capturing Java-level deadlock |
| `lab05/deadlock.md` | Task 5 | Deadlock thread analysis and lock-ordering fix |
| `lab05/guarded-by.md` | Task 5 | Guard documentation for every mutable shared field |
| `lab05/challenge.md` | Challenge | Explanation of `while` vs. `if`, `notifyAll` vs. `notify`, and `signal` |

## Reused Inputs
- `BranchAccumulator`, `PoolReportEngine`, `SequentialReportEngine`, `ReportEngine`, `CsvTransactionParser`, `SalesDataGenerator`, and `model` records: reused from `lab-04` / fallback kit.

## Change Log
| Date | Who | What |
|------|-----|------|
| 2026-12-10 | Kong Sophanha | Completed Setup and Tasks 1–4 (`RunningTotals`, `SynchronizedRunningTotals`, `AtomicRunningTotals`, `SharedTotalsReportEngine`, tests, and timings) |
| 2026-12-10 | Chhi Layhorng | Completed Task 5 and Challenge (`BranchLedger`, `RevenueCorrections`, `DeadlockDemo`, `BoundedBuffer`, `ConditionBuffer`, `ProducerConsumerReportEngine`, tests, and docs) |
