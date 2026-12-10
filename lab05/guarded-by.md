# Lab-05: Shared Mutable Fields and Concurrency Guards

| Class | Field | Guard | Why |
|-------|-------|-------|-----|
| `SynchronizedRunningTotals` | `rows`, `revenue`, `byCategory` | lock of `this` | All three fields change together as a compound operation in `add()` and are read consistently in synchronized getters. |
| `AtomicRunningTotals` | `rows` | `LongAdder` (thread-safe/atomic) | High-contention counter incremented on every row without explicit locking. |
| `AtomicRunningTotals` | `revenue` | `AtomicReference` (CAS) | Atomically updates immutable `BigDecimal` via `accumulateAndGet(r, BigDecimal::add)`. |
| `AtomicRunningTotals` | `byCategory` | `ConcurrentHashMap` | Thread-safe map updated atomically per key via `merge()`. |
| `SharedBranchTotals` | `acc` | lock of `this` | Wraps non-thread-safe `BranchAccumulator` so concurrent `add()` and `copy()` calls do not interleave. |
| `SharedTotalsReportEngine` | `open`, `peakOpen` | `AtomicInteger` | Tracks current and maximum concurrent open files across worker threads via atomic increments and `accumulateAndGet`. |
| `BranchLedger` | `revenue` | lock of `this` | Protects read-modify-write updates in `add()` and ensures memory visibility in `revenue()`. |
| `BoundedBuffer` | `items` | lock of `this` | Protects deque mutations and `wait()`/`notifyAll()` condition predicates (`size() == capacity`, `isEmpty()`). |
| `ConditionBuffer` | `items` | `ReentrantLock` (`lock`) | Protects deque mutations and coordinates `notFull` and `notEmpty` condition queues. |
