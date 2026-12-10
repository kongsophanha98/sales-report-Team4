# Lab-05 Task 1: the lost update

CPU: Intel i9-13900HX 32 logical processors

| Threads | Rows per file | Wrong runs (of 20) | Lowest rows seen | Expected rows |
|---------|---------------|--------------------|------------------|---------------|
| 1       | 50            |                    |                  | 4500          |
| 2       | 50            |                    |                  | 4500          |
| 8       | 50            |                    |                  | 4500          |
| 8       | 500           |                    |                  | 44987         |

## Timeline: how `rows++` loses one row (rows = 41 before)

| T1                     | T2                     |
|------------------------|------------------------|
| read rows → 41         |                        |
|                        | read rows → 41         |
| compute 41 + 1 = 42    |                        |
|                        | compute 41 + 1 = 42    |
| write rows = 42        |                        |
|                        | write rows = 42        |
í
Two rows were added, but `rows` is 42 instead of 43: one update is lost.

## Why is it correct with one thread, and why do more threads lose more updates?

With one thread, updates happen sequentially, so every increment is counted correctly. With multiple threads, they may read and write the same value simultaneously, causing race conditions and lost updates.
