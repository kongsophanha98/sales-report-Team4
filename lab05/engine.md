# Lab-05 Task 4: SharedTotalsReportEngine

CPU: Intel(R) Core(TM) Ultra 9 275HX, 24 cores (24 logical processors)

## Proving the Stress Test Can Fail (without `synchronized` on `SharedBranchTotals.add`)

Removing `synchronized` from `SharedBranchTotals.add(SaleTransaction)` and running `mvn -q test` causes `SharedTotalsReportEngineTest` to fail immediately on run 1 because concurrent tasks lose updates on the shared `BranchAccumulator`:

```text
[ERROR] Tests run: 2, Failures: 1, Errors: 0, Skipped: 0, Time elapsed: 0.475 s <<< FAILURE! -- in edu.itc.salesreport.engine.SharedTotalsReportEngineTest
[ERROR] edu.itc.salesreport.engine.SharedTotalsReportEngineTest.fiftyRunsEqualTheSequentialReport -- Time elapsed: 0.076 s <<< FAILURE!
org.opentest4j.AssertionFailedError: branches, run 1 ==>
  expected: <[BranchSummary[branch=BTB, revenue=97786.72, discounts=988.48, receipts=3028, averageBasket=32.29, ...],
               BranchSummary[branch=PNH, revenue=96616.08, discounts=1053.92, receipts=3006, averageBasket=32.14, ...],
               BranchSummary[branch=REP, revenue=95926.08, discounts=993.12, receipts=3042, averageBasket=31.53, ...]]>
  but was:  <[BranchSummary[branch=BTB, revenue=77262.78, discounts=841.32, receipts=2842, averageBasket=27.19, ...],
               BranchSummary[branch=PNH, revenue=83663.18, discounts=963.94, receipts=3004, averageBasket=27.85, ...],
               BranchSummary[branch=REP, revenue=79814.63, discounts=865.36, receipts=3039, averageBasket=26.26, ...]]>
```

Restoring `synchronized` on `SharedBranchTotals.add` makes all 50 runs pass (`Tests run: 2, Failures: 0`).

## Engine Timing (`EngineTiming 2000 8`)

Dataset: September 2026, 90 files × 2,000 rows = 180,000 rows, 8 worker threads, 1 warm-up + 5 measured runs (median in ms).

| Engine | Median (ms) | All 5 runs (ms) | Matches sequential? |
|---|---:|---|---|
| `SequentialReportEngine` | 150 | [133, 141, 150, 153, 192] | `true` |
| `PoolReportEngine` | 30 | [26, 29, 30, 31, 40] | `true` |
| `SharedTotalsReportEngine` | 90 | [88, 89, 90, 92, 112] | `true` |

Peak open files (`SharedTotalsReportEngine`, `Semaphore(4)`): **4**

## Sharing vs. Not Sharing

`PoolReportEngine` is much faster (30 ms vs. 90 ms) because each file task writes into its own private `BranchAccumulator` with zero locking or contention, and the main thread only merges 90 small summaries once at the end. In `SharedTotalsReportEngine`, all 8 worker threads contend on just three `SharedBranchTotals` monitor locks on every single row (180,000 lock acquisitions) and are also capped to 4 concurrent file reads by `Semaphore(4)`. You would still choose a shared, locked total when you need live running totals visible while workers are still processing (for example, a live dashboard or progress counter), when keeping a separate per-task accumulator would consume too much memory (such as huge distinct-key sets across many tasks), or when updates arrive as a continuous stream that never finishes cleanly for an end-of-batch merge.
