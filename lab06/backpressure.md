# Back-pressure with Flow · challenge

## Method

The small dataset contains 449,959 valid rows. The sequential revenue is 4,848,903.39 USD. Each configuration ran in a separate JDK 25 JVM. The parser saves each batch with a simulated 1 ms delay. Buffer size and batch size are command-line arguments after the data directory. Heap peaks sum the peak usage of heap pools, so they are approximate. Flow reports the publisher's estimated maximum lag. The unbounded queue size is sampled every 10,000 rows and can miss the true peak.

## Results

| Mode | Max heap | Buffer | Batch | Rows buffered | Wall ms | Peak heap MB | Outcome |
|---|---|---:|---:|---:|---:|---:|---|
| Flow | 1 GB | 256 | 256 | 288 | 4238 | 165 | Correct |
| Unbounded | 1 GB | — | 256 | 417232 | 4394 | 215 | Correct |
| Flow | 48 MB | 256 | 256 | 288 | 4312 | 44 | Correct |
| Unbounded | 48 MB | — | 256 | — | — | — | OutOfMemoryError |
| Flow | 1 GB | 256 | 16 | 272 | 59792 | 164 | Correct |
| Flow | 1 GB | 256 | 1024 | 288 | 1961 | 165 | Correct |
| Flow | 1 GB | 32 | 256 | 36 | 4424 | 165 | Correct |
| Flow | 1 GB | 1024 | 256 | 1152 | 4253 | 165 | Correct |

All successful runs returned revenue 4,848,903.39 USD. The Flow subscriber requests one batch on subscription and requests the next batch after parsing and saving. The publisher blocks when its buffer fills. The unbounded reader can enqueue almost the entire dataset while the parser is still working. Smaller batches incur the 1 ms save delay more often.

Dropping rows when the buffer fills would understate revenue and discounts and could change receipt and category totals. Sales reports need every valid transaction. Blocking the reader preserves rows while limiting the number waiting in memory.

## Reproduce

From the project root after compiling and generating data, run the following with JDK 25.

```powershell
java -Xmx1g -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data 256 256
java -Xmx1g -cp target/classes edu.itc.salesreport.ingest.FlowIngestion unbounded data
java -Xmx48m -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data
java -Xmx48m -cp target/classes edu.itc.salesreport.ingest.FlowIngestion unbounded data
java -Xmx1g -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data 256 16
java -Xmx1g -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data 256 1024
java -Xmx1g -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data 32 256
java -Xmx1g -cp target/classes edu.itc.salesreport.ingest.FlowIngestion flow data 1024 256
```
