# Distributed Task Scheduler

![CI](https://github.com/Ishita-hub-art/distributed-task-scheduler/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen) 
![License](https://img.shields.io/badge/License-MIT-blue)

A production-style distributed task scheduler built with **Java 17**, **Spring Boot**, **PostgreSQL**, and **Redis**. The API and workers run as separate processes from the same container image, so the system can scale horizontally.

## Architecture

```
Client -> REST API -> PostgreSQL (durable job store)
                  -> Redis ready queue
                              |
                       Worker pool (N replicas)
                              |
                    execution history in PostgreSQL
```

- **API role** (`APP_ROLE=api`): creates jobs, dispatches due jobs to Redis every second.
- **Worker role** (`APP_ROLE=worker`): claims jobs with a Redis lease, executes them, heartbeats through the lease TTL, and retries failures with backoff.
- **PostgreSQL** stores job definitions and execution history.
- **Redis** provides the ready queue and distributed leases.

## Features

- Immediate, delayed, and cron-scheduled jobs.
- Pluggable job handlers for `email`, `report`, `image`, and a default demo handler.
- Prometheus metrics for completed, failed, and job duration.
- A landing page at `/` that explains the project to visitors.
- Durable job store with Flyway migrations.
- At-least-once execution with idempotency-friendly design.
- Redis leases so only one worker runs a job.
- Stale-job recovery: if a worker crashes mid-job, the job is requeued after a 90-second timeout.
- Retry backoff and max retry limit.
- Execution history per job.
- Health and metrics endpoints via Actuator.
- Docker Compose for one-command local startup.

## Run Locally

```bash
docker compose up --build
```

API: http://localhost:8080

Interactive API docs: http://localhost:8080/swagger-ui.html

## API Examples

Create an immediate job:

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{"name":"hello","payload":"hello world","scheduleType":"IMMEDIATE"}'
```

Create a cron job every minute:

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{"name":"every-minute","payload":"tick","scheduleType":"CRON","cronExpression":"0 * * * * *"}'
```

Create a delayed job:

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{"name":"later","payload":"delayed","scheduleType":"DELAYED","runAt":"2026-12-13T15:00:00Z"}'
```

Create a job that fails and retries (payload contains FAIL):

```bash
curl -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{"name":"retry-demo","payload":"FAIL","scheduleType":"IMMEDIATE","maxRetries":2}'
```

List jobs:

```bash
curl "http://localhost:8080/api/jobs?status=PENDING"
```

Get execution history:

```bash
curl http://localhost:8080/api/jobs/<job-id>/executions
```

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `APP_ROLE` | `api` | `api` or `worker` |
| `WORKER_ID` | `worker-1` | Unique worker identifier |
| `DB_URL` | local Postgres | JDBC URL |
| `DB_USER` | `scheduler` | Database user |
| `DB_PASSWORD` | `scheduler` | Database password |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `PORT` | `8080` | API port |




00 ./scripts/load-test.sh
```

Then inspect queue behavior and worker logs:

```bash
docker compose logs -f worker
curl "http://localhost:8080/api/jobs?size=5"
```

Prometheus metrics: `http://localhost:8080/actuator/prometheus`

## Verify the Build

```bash
docker compose up --build
```

Then in another terminal:

```bash
curl http://localhost:8080/actuator/health
```

You should see `{"status":"UP"}`. Submit an immediate job and watch the worker logs for `Executing job` and `completed`.

## Project Structure

```
src/main/java/com/example/scheduler
├── api/          REST controllers and DTOs
├── domain/       JPA entities and enums
├── repository/   Spring Data repositories
├── scheduler/    Due-job dispatcher
├── service/      Job business logic
└── worker/       Worker loop and job execution
```







