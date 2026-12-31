# Lab-06 · Concept of Multitasking

| File | Task | Content |
|---|---|---|
| observations.md | 1 | Process and thread observations |
| thread-dump.txt | 1 | JVM thread dump |
| io-results.md | 2 | Waiting-work benchmarks |
| cpu-results.md | 3 | Computing-work benchmarks |
| process-run.md | 4 | Worker runs and failure drills |
| comparison.md | 5 | Two runs of four models |
| adr-006-multitasking-model.md | 5 | Proposed architecture decisions and review status |
| backpressure.md | Challenge | Flow and unbounded ingestion experiments |
| README.md | All | File index and change log |

## Source files added for Part 5 and the challenge

| File | Purpose |
|---|---|
| src/main/java/edu/itc/salesreport/ipc/ModelComparison.java | Compare all four engines |
| src/main/java/edu/itc/salesreport/ingest/FlowIngestion.java | Bounded and unbounded ingestion |
| src/test/java/edu/itc/salesreport/ingest/FlowIngestionTest.java | Check totals and bounded buffering |

## Inputs reused

| Input | From | Commit |
|---|---|---|
| ReportEngine, SequentialReportEngine, PoolReportEngine, SalesDataGenerator | Lab-04 implementation in repository | eb18eb4 |
| ExecutorReportEngine, CpuMeter, ReportCheck | Lab-06 setup | eb18eb4 |
| ProcessReportEngine, WorkerMain, SummaryLine | Lab-06 Task 4 | 11c82ee |

## Change log

| Date | Author(s) | Change |
|---|---|---|
| 2026-12-30 | Lab team | Recorded Tasks 1–4 in prior commits |
| 2026-12-30 | Lab team | Added model comparison, ADR, Flow ingestion and challenge results. Maven verify passed. Peer review remains pending. |
