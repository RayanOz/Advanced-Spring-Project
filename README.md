# Advanced-Spring-Project

A Java project exploring the Dining Philosopher Problem through Spring Boot microservices

## Project Architecture

- **`DinerPhilosophes/` — Centralized Dining Philosophers & Event Monitoring**
  - `philosopher-service`: Autonomous philosopher lifecycle (`THINKING`, `HUNGRY`, `EATING`, `DONE`) with local logical clocks and Kafka event publishing.
  - `supervisor-service`: Centralized fork state manager with atomic pair acquisition (`acquirePair` / `releasePair`).
  - `monitor-service`: Consumes philosopher state transitions from Apache Kafka (or HTTP fallback) and exposes the event history.
- **`dinner-philo-distributed/` — Distributed Coordination & Graph Processing**
  - `module-33-token-protocol`: Distributed HTTP token-based mutual exclusion protocol.
  - `module-34-zookeeper-lock`: Distributed fork locking using Apache ZooKeeper and Apache Curator (`InterProcessMutex`).
  - `module-35-master-worker-graph`: Master–Worker distributed computation on graphs (vertex partitioning, degree calculation with straggler/failover handling, parallel BFS reachability, and sequential vs. distributed benchmarking).

## Prerequisites

- **Docker** and **Docker Compose** 
- **Java 17** and **Maven** (for running modules or tests locally)

## Running the Project (Docker Compose)

1. From the repository root, build and start all services:

   docker compose up --build -d

2. Check that all containers are running:

   docker compose ps

3. View live logs (for example, the centralized simulation with Kafka):

   docker compose logs -f monitor-service supervisor-service philosopher-1 philosopher-2 philosopher-3

4. Stop and remove containers:

   docker compose down

## Running Tests Locally

Each service can be tested independently with Maven (use `.\mvnw.cmd`):

# DinerPhilosophes services
./DinerPhilosophes/philosopher-service/mvnw -f DinerPhilosophes/philosopher-service/pom.xml test
./DinerPhilosophes/supervisor-service/mvnw -f DinerPhilosophes/supervisor-service/pom.xml test
./DinerPhilosophes/monitor-service/mvnw -f DinerPhilosophes/monitor-service/pom.xml test

# Distributed modules
./dinner-philo-distributed/module-33-token-protocol/mvnw -f dinner-philo-distributed/module-33-token-protocol/pom.xml test
./dinner-philo-distributed/module-34-zookeeper-lock/mvnw -f dinner-philo-distributed/module-34-zookeeper-lock/pom.xml test
./mvnw -f dinner-philo-distributed/module-35-master-worker-graph/pom.xml test
