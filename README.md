# Spring Boot Price Monitor API

A **Java 17 / Spring Boot 3** scheduled data & price monitoring API designed for e-commerce tracking, competitor intelligence, and automated alerting with **Redis diff caching** and outbound **webhook notifications**.

## Architecture

```text
[@Scheduled Polling Engine]
        │
        ▼
[Target Price / Data Fetcher] ──▶ [Redis Diff Cache (Last Known Price)]
                                           │
                                    (Change Detected)
                                           │
                        ┌──────────────────┴──────────────────┐
                        ▼                                     ▼
             [History Persistence]                [Alert Webhook Dispatcher]
             (Audit & Price Trail)                (Slack / Discord / Custom)
```

## Key Features
- **Scheduled Monitoring:** Configurable `@Scheduled` intervals for tracking product URLs or external JSON feeds.
- **Redis Diff Caching:** Compares live prices against cached snapshots in Redis to eliminate noisy duplicate alerts.
- **REST API Endpoints:**
  - `POST /api/v1/monitors` — Register a new target URL, threshold, and webhook callback.
  - `GET /api/v1/monitors/{id}/history` — Retrieve historical price snapshots and change events.
- **Container-Ready:** Multi-stage `Dockerfile` for fast deployment to Railway, Render, Fly.io, or AWS ECS.

## Quick Start

```bash
# Build and run locally
mvn spring-boot:run

# Or run with Docker
docker build -t springboot-price-monitor-api .
docker run -p 8080:8080 -e REDIS_HOST=host.docker.internal springboot-price-monitor-api
```

## Contact
Built by **Shuai Wang** — [Contra Portfolio](https://contra.com/2rl07cm2/services) | [X (@Ws19985)](https://x.com/Ws19985)
