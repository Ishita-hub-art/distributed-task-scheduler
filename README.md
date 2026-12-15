# Distributed Task Scheduler

![CI](https://github.com/YOUR_USERNAME/distributed-task-scheduler/actions/workflows/ci.yml/badge.svg)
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

## Deploy

### Railway

1. Create a PostgreSQL service and a Redis service.
2. Deploy this repo as a service using the Dockerfile. Set `APP_ROLE=api` and inject `DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`.
3. Duplicate the service, set `APP_ROLE=worker`, and set a unique `WORKER_ID` per replica.
4. Scale workers independently.

### Render

1. Create a Web Service from the repo (Docker environment).
2. Add a managed PostgreSQL and Redis instance.
3. Set the same environment variables.
4. Create a second service for workers with `APP_ROLE=worker`.

### Fly.io

```bash
fly launch
fly postgres create
fly redis create
fly secrets set APP_ROLE=api DB_URL=... REDIS_HOST=...
fly deploy
```

Deploy workers as a separate app or process group with `APP_ROLE=worker`.

## Load Test

```bash
chmod +x scripts/load-test.sh
COUNT=500 ./scripts/load-test.sh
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

## Demo That Impresses Interviewers

1. Submit a cron job that runs every minute.
2. Scale workers to two replicas.
3. Kill one worker while a job is running.
4. Show the lease expiring and another worker retrying the job.
5. Show the execution history proving exactly where the retry happened.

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

## Deploy on Render

1. Push the repo to GitHub first.
2. Create a **PostgreSQL** instance on Render and copy its internal connection URL.
3. Create a **Key Value (Redis)** instance and copy its internal host and port.
4. Create a **Web Service** from your GitHub repo, choose Docker, and set:
   - `APP_ROLE=api`
   - `DB_URL`, `DB_USER`, `DB_PASSWORD` from PostgreSQL
   - `REDIS_HOST`, `REDIS_PORT` from Key Value
5. Create a second **Web Service** from the same repo for the worker:
   - `APP_ROLE=worker`
   - `WORKER_ID=worker-1`
   - Same database and Redis variables
6. Set the API health check path to `/actuator/health`.

## Deploy on Railway

1. Push the repo to GitHub first.
2. Create a new project and add **PostgreSQL** and **Redis**.
3. Deploy the repo as a service from GitHub. Railway detects the Dockerfile.
4. Add `APP_ROLE=api` and reference the database/Redis variables.
5. Duplicate the service, set `APP_ROLE=worker` and a unique `WORKER_ID`.
6. Generate a public domain for the API service only.

## Publish to GitHub

```bash
git init
git add .
git commit -m "Initial commit: distributed task scheduler"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/distributed-task-scheduler.git
git push -u origin main
```

Replace `YOUR_USERNAME` in the remote URL and in the CI badge at the top of this file.

## Notes

The demo handler sleeps for three seconds and fails when the payload contains `FAIL`. Replace `runHandler` with real task types, or route payloads to registered handlers by name. For production, add per-job idempotency keys, a dead-letter queue, and Prometheus metrics.
