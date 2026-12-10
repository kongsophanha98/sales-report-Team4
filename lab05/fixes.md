# Lab 05 — Concurrency Fixes & Timing Notes

## Environment
* **CPU:** 13th Gen Intel(R) Core(TM) i5-13420H
* **Cores:** 12
* **Dataset:** 2026-09, owsPerFile=2000 (ows=179977)

## Task 2: SynchronizedRunningTotals & Failure Modes
* **Why synchronized (this) works:** Every mutation (ows++, evenue = revenue.add(r), yCategory.merge(...)) and every reader (ows(), evenue(), evenueByCategory()) acquires the monitor lock on the same SynchronizedRunningTotals instance, giving mutual exclusion and a happens-before edge across threads.
* **Keeping 	.revenue() outside synchronized:** 	 is local/immutable per transaction and does not touch shared fields on 	his, so computing  = t.revenue() outside the lock shortens the critical section without risking data races.
* **Why synchronized (new Object()) fails:** Allocating 
ew Object() on each dd call creates a brand-new lock object every time, so concurrent threads do not block each other and still race on ows, evenue, and yCategory.
* **Why olatile on ows and evenue is not enough:** olatile guarantees visibility and ordering of single reads/writes, but ows++ (read-modify-write) and evenue = revenue.add(r) are compound actions that still lose updates under concurrent threads, and HashMap is not thread-safe.

## Task 3: AtomicRunningTotals & Contention
* **Why getOrDefault + put fails on ConcurrentHashMap:** Even though individual ConcurrentHashMap calls are atomic, getOrDefault followed by put is a two-step check-then-act sequence; two threads can read the same prior category total and overwrite one another's addition. yCategory.merge(t.category(), r, BigDecimal::add) performs the lookup and update atomically for that key.
* **Timing results (1 warm-up + 5 measured runs, median in ms):**

| impl | threads | median ms | all runs |
| --- | ---: | ---: | --- |
| sync | 1 | 18 | [16, 18, 18, 19, 27] |
| sync | 2 | 39 | [26, 38, 39, 53, 72] |
| sync | 4 | 58 | [41, 55, 58, 67, 69] |
| sync | 8 | 37 | [36, 36, 37, 41, 51] |
| tomic | 1 | 29 | [18, 26, 29, 30, 31] |
| tomic | 2 | 52 | [42, 50, 52, 66, 70] |
| tomic | 4 | 38 | [37, 37, 38, 39, 48] |
| tomic | 8 | *pending* | *paste atomic 8 output here* |

* **Why adding threads does not give linear speedup:** All worker threads update the same shared RunningTotals object (synchronized lock contention on 	his, or CAS retries on AtomicReference<BigDecimal> and bucket contention/coordination in LongAdder and ConcurrentHashMap), plus thread scheduling and BigDecimal allocation overhead.