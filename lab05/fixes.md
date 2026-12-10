# Lab-05 Tasks 2 & 3: Concurrency Fixes and Timing

CPU: Intel(R) Core(TM) Ultra 9 275HX, 24 cores (24 logical processors)

## Task 2: `SynchronizedRunningTotals`

- **Experiment 1 — Wrong lock (`synchronized (new Object())`):**
  - Result (20 runs, 8 threads, 50 rows/file): **20 wrong of 20**, lowest rows **1160 of 4500**.
  - Reason: Each call to `add` creates a brand-new `Object` monitor, so every thread locks a different object and mutual exclusion never happens; threads still race on `rows`, `revenue`, and `byCategory`.
- **Experiment 2 — `volatile` on `rows` and `revenue` (no lock):**
  - Result (20 runs, 8 threads, 50 rows/file): **20 wrong of 20**, lowest rows **1965 of 4500**.
  - Reason: `volatile` only guarantees visibility and ordering of single reads and writes, not atomicity of compound read-modify-write actions like `rows++` or `revenue = revenue.add(r)` (and `HashMap` is not thread-safe).
- **Why `t.revenue()` is computed before the `synchronized` block:**
  - `t` is an immutable `SaleTransaction` and `t.revenue()` does not read or write any shared field of `this`, so computing it outside the `synchronized (this)` block keeps the critical section shorter and reduces lock hold time without risking a data race.

## Task 3: `AtomicRunningTotals` and Timing

- **Why `getOrDefault` + `put` on `ConcurrentHashMap` still loses updates:**
  - Result (20 runs, 8 threads, 50 rows/file): **20 wrong of 20**, even though `rows=4500` and `revenue=47043.42` were right.
  - Sample run vs. baseline:
    - Actual `byCategory`: `{Beverages=4285.87, Electronics=14618.13, Grocery=8962.24, Household=5437.02, Personal Care=9985.35, Stationery=3574.82}`
    - Expected `byCategory`: `{Beverages=4318.67, Electronics=14656.23, Grocery=9010.30, Household=5449.62, Personal Care=10020.18, Stationery=3588.42}`
  - Reason: Although `getOrDefault` and `put` are individually thread-safe on `ConcurrentHashMap`, calling them as two separate operations is a non-atomic check-then-act sequence; two threads can read the same old category sum and overwrite each other's update. Replacing both lines with `byCategory.merge(t.category(), r, BigDecimal::add)` performs the lookup and addition atomically per key (0 wrong of 20).

### Timing results (`TotalsTiming 2000`: 179,977 rows, 1 warm-up + 5 measured runs, median in ms)

CPU: Intel(R) Core(TM) Ultra 9 275HX, 24 cores (24 logical processors)

| impl | threads | median ms | all runs (ms) |
|---|---:|---:|---|
| sync | 1 | 19 | [18, 18, 19, 20, 20] |
| sync | 2 | 34 | [26, 31, 34, 35, 46] |
| sync | 4 | 32 | [30, 30, 32, 32, 33] |
| sync | 8 | 31 | [30, 30, 31, 31, 31] |
| atomic | 1 | 19 | [18, 18, 19, 19, 34] |
| atomic | 2 | 30 | [25, 29, 30, 33, 34] |
| atomic | 4 | 39 | [38, 39, 39, 40, 40] |
| atomic | 8 | 53 | [50, 51, 53, 54, 54] |

- **Do more threads make these totals faster? Why or why not?**
  - No — 1 thread (19 ms) is the fastest for both `sync` and `atomic`, and adding threads slows both down (up to 31–34 ms for `sync` and 53 ms for `atomic`). Because every single row updates the exact same shared variables, there is heavy **contention**: threads either block waiting on the single `this` monitor lock in `SynchronizedRunningTotals` or repeatedly fail and retry compare-and-swap (CAS) loops on `AtomicReference<BigDecimal>` and shared category keys in `AtomicRunningTotals`, spending more time fighting over cache lines than doing useful work.
