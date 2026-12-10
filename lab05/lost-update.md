# Lab-05 Task 1: the lost update

CPU: Intel(R) Core(TM) Ultra 9 275HX, 24 cores (24 logical processors)

| Threads | Rows per file | Wrong runs (of 20) | Lowest rows seen | Expected rows |
|---------|---------------|--------------------|------------------|---------------|
| 1       | 50            | 0                  | 4500             | 4500          |
| 2       | 50            | 20                 | 3059             | 4500          |
| 8       | 50            | 20                 | 1215             | 4500          |
| 8       | 500           | 20                 | 7199             | 44987         |

## Timeline: how `rows++` loses one row (rows = 41 before)

| T1 | T2 |
|----|----|
| read `rows` → 41 | |
| | read `rows` → 41 |
| compute `41 + 1 = 42` | |
| | compute `41 + 1 = 42` |
| write `rows = 42` | |
| | write `rows = 42` |

Two rows were added, but `rows` is 42 instead of 43: one update is lost.

## Why is it correct with one thread, and why do more threads lose more updates?

With one thread, every read-modify-write and check-then-act finishes before the next update starts, so no two increments can overlap. With more threads running concurrently on the same unguarded fields, more threads read the same stale value before any of them writes back, so more updates overwrite each other and are lost.
