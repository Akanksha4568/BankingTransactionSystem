# Performance Benchmark and Analysis

## 1. Objective

The purpose of this benchmark is to evaluate the performance and scalability of the Multi-Threaded Banking Transaction Processing System under different thread-pool configurations.

The benchmark measures transaction processing throughput, execution time, database persistence, audit record creation, and account balance consistency.

## 2. Benchmark Configuration

| Parameter | Value |
|---|---|
| Total transactions | 50,000 |
| Number of benchmark accounts | 10 |
| Transaction type | Deposit |
| Amount per transaction | INR 1.00 |
| Batch size | 500 |
| Database | PostgreSQL |
| Processing mechanism | Bounded ThreadPoolExecutor |
| Queue capacity | 1,000 |
| Transaction persistence | JDBC |
| Audit mechanism | Transaction audit records |

Each historical benchmark run used the same transaction workload. Only the configured worker-thread count was changed.

## 3. Historical Performance Results

| Worker Threads | Execution Time (seconds) | Throughput (TPS) |
|---:|---:|---:|
| 1 | 125.71 | 397.74 |
| 5 | 42.73 | 1,170.18 |
| 10 | 46.13 | 1,083.84 |
| 20 | 60.82 | 822.12 |

TPS means Transactions Per Second.

The five-worker configuration achieved the highest throughput among these four historical measurements.

## 4. Latest Benchmark Run

A subsequent benchmark was executed using the configured ten-worker transaction pool.

| Parameter | Result |
|---|---:|
| Worker threads | 10 |
| Submitted transactions | 50,000 |
| Successful transactions | 50,000 |
| Failed transactions | 0 |
| Execution time | 72.65 seconds |
| Throughput | 688.25 TPS |
| Database transaction records | 50,000 |
| Successful database records | 50,000 |
| Database audit records | 50,000 |
| Account balance validation | Passed |
| Automated benchmark test | Passed |

The latest run completed successfully, with all expected account balances verified and cleanup completed.

This is a separate measurement and should not be treated as a replacement for the historical ten-worker result.

## 5. Historical Data Integrity Results

All four historical benchmark configurations successfully processed 50,000 transactions.

Each benchmark account received 5,000 deposits of INR 1.00, resulting in an expected final balance of INR 5,000.00.

All account balances matched the expected values.

## 6. Performance Analysis

### 6.1 Single Worker

The single-worker configuration achieved 397.74 TPS and required 125.71 seconds to process 50,000 transactions.

This configuration provides a sequential-processing baseline.

### 6.2 Five Workers

The five-worker configuration achieved the highest historical throughput of 1,170.18 TPS, completing the workload in 42.73 seconds.

Compared with one worker, throughput improved by approximately 194%.

### 6.3 Ten Workers

The historical ten-worker configuration achieved 1,083.84 TPS.

The latest separate ten-worker run achieved 688.25 TPS. The difference illustrates that benchmark results can vary with machine load, JVM warm-up, database state, and other environmental conditions.

### 6.4 Twenty Workers

The twenty-worker configuration achieved 822.12 TPS and required 60.82 seconds.

Increasing worker threads did not consistently improve throughput. Possible bottlenecks include database connections, account-row locks, CPU resources, and database I/O.

These resources were not independently profiled.

## 7. Observations

1. Increasing worker threads from one to five significantly improved historical throughput.
2. Five workers delivered the highest throughput among the four historical configurations.
3. Increasing the pool size beyond five did not improve those historical measurements.
4. The latest ten-worker benchmark also completed successfully.
5. Database transaction and audit records were verified.
6. No transaction failures occurred in the reported benchmark runs.

## 8. Conclusion

The benchmark demonstrates that the system can process 50,000 database-backed transactions while maintaining transaction persistence, auditability, and account balance consistency.

Five workers achieved the highest throughput in the historical four-configuration comparison, at 1,170.18 TPS.

The latest ten-worker run achieved 688.25 TPS. These results demonstrate why repeated measurements are important before selecting a production thread-pool configuration.

Additional repeated tests and database resource monitoring would be required to establish the optimal production configuration.

## 9. Limitations

- Each worker configuration was measured in an individual historical run.
- Results may vary due to machine load, database cache state, JVM warm-up, and other environmental factors.
- CPU, memory, connection-pool utilization, and database wait times were not independently profiled.
- The benchmark used deposit transactions against ten accounts and does not represent every possible production workload.
- The results are measurements from the local development environment, not a production capacity guarantee.
