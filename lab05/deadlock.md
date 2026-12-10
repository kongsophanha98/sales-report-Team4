# Lab-05 Task 5: Deadlock Analysis and Fix

## Java-Level Deadlock Excerpt

```text
Found one Java-level deadlock:
=============================
"clerk-PNH-to-REP":
  waiting to lock monitor 0x0000025799079550 (object 0x0000000715548bd8, a edu.itc.salesreport.engine.BranchLedger),
  which is held by "clerk-REP-to-PNH"

"clerk-REP-to-PNH":
  waiting to lock monitor 0x0000025799079620 (object 0x0000000715621d48, a edu.itc.salesreport.engine.BranchLedger),
  which is held by "clerk-PNH-to-REP"
```

## Thread State & Lock Ownership

| Thread | State | Lock Held | Lock Waited For | Source Line |
|--------|-------|-----------|-----------------|-------------|
| `clerk-PNH-to-REP` | `BLOCKED (on object monitor)` | `BranchLedger` (`PNH`, `0x0000000715621d48`) | `BranchLedger` (`REP`, `0x0000000715548bd8`) | `RevenueCorrections.java:9` |
| `clerk-REP-to-PNH` | `BLOCKED (on object monitor)` | `BranchLedger` (`REP`, `0x0000000715548bd8`) | `BranchLedger` (`PNH`, `0x0000000715621d48`) | `RevenueCorrections.java:9` |

## Explanation and Fix

`moveBroken` locks `from` first and `to` second. When `clerk-PNH-to-REP` locks `PNH` at the exact same moment `clerk-REP-to-PNH` locks `REP`, neither thread can acquire its second lock, creating a circular wait.

In `RevenueCorrections.move`, we enforce a **global lock ordering** by comparing branch codes alphabetically (`from.branch().compareTo(to.branch()) < 0`). Both threads always lock `PNH` before `REP`, eliminating circular wait and making deadlock impossible.
