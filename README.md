# Dining Philosophers Lab

![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0-6DB33F)
![License](https://img.shields.io/badge/license-All%20rights%20reserved-red)

Ten solutions of Dijkstra's **dining philosophers problem** implemented with
`java.util.concurrent`, an interactive Swing visualisation, an automated benchmark
and Excel reports - built to *compare* deadlock-avoidance strategies, not just to implement one.

![Simulation](docs/screenshot.png)

## Features

- **10 algorithms** behind one `DiningStrategy` interface (Strategy pattern)
- **Live visualisation**: philosophers coloured by state, forks moving between hands,
  starvation highlight, Chandy-Misra clean/dirty forks, throughput and fairness charts
- **Deadlock detection**: progress watchdog + `ThreadMXBean.findDeadlockedThreads()`
- **Safety referee**: an independent CAS-based monitor proves no two neighbours ever eat together
- **Starvation deaths**: optional *time to die* - a philosopher waiting too long starves, drops its forks
  and leaves the table
- **Benchmark**: full factorial experiment (strategy x workload x table size x thread type),
  warm-up, repetitions, 95% confidence intervals
- **Reports**: `.xlsx` with native Excel charts (Apache POI) and `.csv` for pandas/R
- **Platform vs virtual threads** (JEP 444) as an experiment dimension
- **Tests**: contract tests run against every strategy, deadlock reproduction,
  interruptibility, fairness, randomised stress tests; JaCoCo coverage; GitHub Actions CI

## Algorithms

| # | Strategy | Java mechanism | Breaks Coffman condition | Deadlock-free | Starvation-free |
|---|----------|----------------|--------------------------|:-------------:|:---------------:|
| 1 | Naive (left, then right) | `ReentrantLock` per fork | - | no | no |
| 2 | Resource hierarchy (Dijkstra) | `ReentrantLock` per fork | circular wait | yes | with fair locks |
| 3 | Asymmetric (odd/even) | `ReentrantLock` per fork | circular wait | yes | with fair locks |
| 4 | Waiter / arbitrator | `ReentrantLock` + `Condition` | hold and wait | yes | no |
| 5 | Doorman (semaphore N-1) | `Semaphore` + locks | circular wait | yes | with fair locks |
| 6 | Monitor with states (Tanenbaum) | `Condition[]` | hold and wait | yes | no |
| 7 | Chandy-Misra (clean/dirty forks) | `synchronized`, `wait/notifyAll` | circular wait | yes | yes |
| 8 | tryLock + random back-off | `tryLock()` | hold and wait, no preemption | probabilistic | no |
| 9 | Fair FIFO waiter | `Condition` + queue | hold and wait | yes | yes |
| 10 | Global lock | fair `ReentrantLock` | single resource | yes | yes |

## Quick start

Requirements: JDK 25, Maven 3.9+ (or the bundled wrapper).

```bash
# GUI
./mvnw spring-boot:run

# headless benchmark -> results/benchmark-<timestamp>.xlsx + csv
./mvnw spring-boot:run -Dspring-boot.run.arguments=--dining.mode=benchmark

# tests (+ coverage report in target/site/jacoco/index.html)
./mvnw verify
./mvnw verify -Pstress      # long randomised stress tests
```

Benchmark parameters live in `src/main/resources/application.yml` (`dining.benchmark.*`)
and can be overridden from the command line, e.g. `--dining.benchmark.repetitions=10`.

## Architecture

```mermaid
flowchart LR
    UI[ui - Swing] --> APP[app - Spring Boot]
    APP --> BENCH[benchmark]
    APP --> EXPORT[export - POI / CSV]
    UI --> SIM[simulation - engine, watchdog]
    BENCH --> SIM
    SIM --> STRAT[strategy - 10 algorithms]
    SIM --> METRICS[metrics]
    STRAT --> CORE[core - config, table, contracts]
    METRICS --> CORE
```

The `core`, `strategy`, `simulation`, `metrics` and `benchmark` packages are plain Java with
no framework dependency; Spring only wires the application together.

## Metrics

| Metric | Meaning |
|--------|---------|
| Throughput | meals per second |
| Jain fairness index | (Σx)² / (n·Σx²), 1 = perfectly even meals |
| Waiting time p50/p95/p99/max | time from HUNGRY to EATING |
| Average concurrency | average number of philosophers eating at once (max ⌊n/2⌋) |
| Failed attempts | wasted acquisition rounds (try-lock) |
| Stall status / time to stall | deadlock or livelock detection |

## Results

Benchmark on AMD Ryzen AI 7 350, 8 cores / 16 threads, Windows 11, JDK 25: 10 strategies x 4 workloads x
n = 5, 10, 20, 5 repetitions x 2 s, platform threads, unfair locks.
Full report: [docs/results/benchmark.xlsx](docs/results/benchmark.xlsx)

| Strategy | Throughput, high contention, n=10 [meals/s] | Jain index | Max wait [ms] |
|----------|--------------------------------------------:|-----------:|--------------:|
| Asymmetric (odd/even) | 1160 | 1.000 | 15.9 |
| Chandy-Misra (clean/dirty forks) | 1114 | 1.000 | 13.5 |
| Monitor with states (Tanenbaum) | 1062 | 0.999 | 42.9 |
| Waiter / arbitrator | 1031 | 0.999 | 55.5 |
| Resource hierarchy (Dijkstra) | 916 | 0.976 | 26.0 |
| Fair FIFO waiter | 916 | 1.000 | 22.8 |
| tryLock + random back-off | 892 | 0.890 | 1181.8 |
| Doorman (semaphore N-1) | 508 | 1.000 | 38.3 |
| Naive (left, then right) | 472 | 1.000 | 38.9 |
| Global lock (one at a time) | 259 | 1.000 | 40.3 |

Key findings:

- **Asymmetric scales best** under high contention: 1160 meals/s at n=10 and 2290 at n=20, followed by
  Chandy-Misra and the Tanenbaum monitor. The global lock stays at about 260 meals/s for every table size.
- **tryLock with back-off is the least fair:** Jain index 0.84-0.92 under high contention and pickup-race,
  and a philosopher can wait over 1 s for a meal.
- **Convoy effect of the doorman:** it reaches only about half the throughput of the waiter at n=10
  (508 vs 1031 meals/s), with 1.95 philosophers eating at once on average.
- **Deadlock:** the naive strategy stalled in 60% of the pickup-race runs at n=5 and n=10.
  No safety violations were recorded in any run.

## License

All rights reserved. You may read and run the code to check it; publishing or reusing it requires permission. See [LICENSE](LICENSE).
