# Lab-06 Task 4: One Worker Process per Branch

## Step 2 — Running One Worker by Hand (`WorkerMain`)

### Normal run (`PNH 2026-09 data`) — exit code `0`
```text
[worker 18484] PNH started
SUMMARY|branch=PNH|revenue=1619781.97|discounts=16182.03|receipts=49849|cat.Beverages=143122.95|cat.Electronics=493124.35|cat.Grocery=295478.03|cat.Household=209040.46|cat.Personal Care=356568.32|cat.Stationery=122447.86
[worker 18484] PNH done, 149985 rows
EXIT=0
```

### Missing arguments (`WorkerMain PNH`) — exit code `2`
```text
usage: WorkerMain BRANCH yyyy-MM dataDir
EXIT=2
```

### Unknown branch with no data files (`WorkerMain XYZ 2026-09 data`) — exit code `3`
```text
[worker 16608] XYZ started
[worker 16608] no files for XYZ
EXIT=3
```

## Step 4 — Parent Run (`ProcessReportEngine data`)

```text
parent pid 25448
[worker 28276] PNH started
[worker 15088] BTB started
[worker 29504] REP started
[worker 28276] PNH done, 149985 rows
[worker 15088] BTB done, 149983 rows
[worker 29504] REP done, 149991 rows
PNH pid 28276 exit 0 revenue 1619781.97
REP pid 29504 exit 0 revenue 1616242.32
BTB pid 15088 exit 0 revenue 1612879.10
3 workers finished in 480 ms
```

All three revenues match the `SequentialReportEngine` baseline on `data/` exactly:
- `PNH`: `1619781.97`
- `REP`: `1616242.32`
- `BTB`: `1612879.10`

## Step 5 — Fault Drills

### Crash drill (`WORKER_FAIL=PNH`)
```text
parent pid 25572
[worker 19696] PNH started
Exception in thread "main" java.lang.IllegalStateException: simulated crash in PNH
	at edu.itc.salesreport.ipc.WorkerMain.failIfAsked(WorkerMain.java:51)
	at edu.itc.salesreport.ipc.WorkerMain.main(WorkerMain.java:31)
[worker 40852] BTB started
[worker 26688] REP started
[worker 40852] BTB done, 149983 rows
[worker 26688] REP done, 149991 rows
PNH pid 19696 FAILED: exit code 1
REP pid 26688 exit 0 revenue 1616242.32
BTB pid 40852 exit 0 revenue 1612879.10
3 workers finished in 447 ms
```

### Hang drill (`WORKER_HANG=REP`)
```text
parent pid 22100
[worker 15440] PNH started
[worker 23888] BTB started
[worker 30708] REP started
[worker 15440] PNH done, 149985 rows
[worker 23888] BTB done, 149983 rows
PNH pid 15440 exit 0 revenue 1619781.97
REP pid 30708 FAILED: timeout after 10 s
BTB pid 23888 exit 0 revenue 1612879.10
3 workers finished in 10421 ms
```

After the hang drill, `jcmd -l` listed only `JCmd` itself—**no leftover `WorkerMain` process** remained because `ProcessReportEngine.finish` called `destroyForcibly()` and waited for termination:
```text
37828 jdk.jcmd/sun.tools.jcmd.JCmd -l
```

## Exit Codes Observed

| Exit code | Meaning | Example |
|---:|---|---|
| `0` | Success: branch processed and `SUMMARY\|...` printed on `stdout` | `WorkerMain PNH 2026-09 data` |
| `1` | Worker crashed with an uncaught exception (or was forcibly killed on timeout on Windows) | `WORKER_FAIL=PNH` |
| `2` | Wrong command-line arguments (`EXIT_USAGE`) | `WorkerMain PNH` |
| `3` | No CSV files found for the given branch/month (`EXIT_NO_DATA`) | `WorkerMain XYZ 2026-09 data` |

## Process Isolation Answers

When the `PNH` worker crashed with exit code `1`, **`REP` and `BTB` were completely unaffected**: each ran in its own JVM process with its own memory space, finished normally with exit code `0`, and reported its exact revenue (`1616242.32` and `1612879.10`). If all three branches had run as threads inside a single JVM and one thread had called `System.exit(1)` (or triggered a fatal native crash), the entire JVM process—including `REP`, `BTB`, and the parent coordinator—would have terminated immediately with no results returned.
