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

## License

All rights reserved. You may read and run the code to check it; publishing or reusing it requires permission. See [LICENSE](LICENSE).
