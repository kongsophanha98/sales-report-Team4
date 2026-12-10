# Challenge: Custom Blocking Queues (`BoundedBuffer` & `ConditionBuffer`)

## 1. Why `while` and not `if` around `wait()` / `await()`?
1. **Spurious wakeups:** The JVM and operating system can wake a thread from `wait()` or `await()` even when no `notifyAll()` or `signal()` occurred.
2. **Stolen state between notification and lock re-acquisition:** When a waiting thread is woken up, it still has to re-acquire the monitor lock before continuing. Another producer or consumer thread can slip in first and fill or empty the buffer again. Checking the condition in a `while` loop forces the thread to re-verify that space or an item is actually available before mutating `items`.

## 2. Why `notifyAll()` and not `notify()` in `BoundedBuffer`?
`BoundedBuffer` uses a single monitor (`this`) so both waiting producers (buffer full) and waiting consumers (buffer empty) sit in the **same wait set**. If a producer adds an item to a previously empty buffer and calls `notify()`, the JVM could wake another waiting producer instead of a consumer. That producer sees the buffer is full (or becomes full) and goes back to sleep, leaving all consumers asleep forever (missed signal / deadlock). `notifyAll()` wakes every waiting thread so at least one thread of the opposite role can make progress.

## 3. Why is `signal()` enough in `ConditionBuffer`?
`ConditionBuffer` separates waiting threads into two dedicated `Condition` queues: `notFull` (only producers wait here) and `notEmpty` (only consumers wait here). When a producer adds one item, calling `notEmpty.signal()` is guaranteed to wake a thread from the `notEmpty` queue—which can only be a consumer ready to consume that item. Similarly, `notFull.signal()` only ever wakes a producer, avoiding unnecessary context switches while never risking a missed wakeup.
