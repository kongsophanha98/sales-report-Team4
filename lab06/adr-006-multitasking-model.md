# ADR-006: Multitasking model for the monthly report

- Status: Proposed
- Date: 2026-12-30
- Deciders: Angkor Mart report team
- Reviewed by: Pending review by another pair

## Context

The monthly report combines daily CSV files for PNH, REP and BTB. The big dataset has 90 files and about 1.8 million valid rows. Revenue, discounts, receipts and category totals must match the sequential engine. The native PDF library has crashed twice, so failure isolation matters. The comparison environment exposed 12 logical CPUs. See comparison.md for measurements and environment details.

## Decision

| Part | Model | Evidence |
|---|---|---|
| Download day files | Virtual thread per blocking download | io-results.md reports 111–113 ms for virtual threads and 119–124 ms for pool-256 with simulated waiting. Limit concurrent connections to protect branch servers. |
| Parse and add rows | Bounded platform pool sized to available CPUs | comparison.md reports 534–580 ms for pool-12 versus 2127–2197 ms sequential. Virtual threads were close at 544–557 ms. cpu-results.md found little consistent gain above its CPU-sized pool. |
| Render PDF with native library | Separate renderer JVM | process-run.md shows REP and BTB completed after PNH crashed. comparison.md measures the isolation cost at 1838–1892 ms for the process model. The renderer needs a timeout and an exit-code check. |
| Report viewer UI | JavaFX application thread for UI updates, background executor for report generation | comparison.md shows even the pool needs 534–580 ms. Keep that work off the UI thread and send finished results back through Platform.runLater. |
| Analyst Python script | Separate Python process | process-run.md shows other workers continued after a crash and a hung worker was stopped after 10 s. Use the same bounded wait and collect output and exit status for the script. |

## Consequences

The report keeps CPU work bounded and uses lightweight threads for blocking downloads. Separate processes isolate native code and scripts. The team must manage cancellation, timeouts, process output and failures. Each task owns its partial totals and the coordinator merges them.

## Alternatives rejected

1. Sequential processing for all work is simple, but took 2127–2197 ms for the big report, about four times the pool time.
2. One JVM per branch for all parsing provides isolation, but took 1838–1892 ms and adds startup overhead. Reserve processes for components that need isolation.

## Review

A second pair has not yet reviewed this proposal. Record their names and the change made in response to their feedback after the review.
