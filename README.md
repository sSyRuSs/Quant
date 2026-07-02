# Crypto Quant Dashboard

Production-oriented starter for a low-latency crypto derivatives dashboard tracking BTC, ETH, and SOL.

## System Architecture Overview

The app is split into a Next.js dashboard, a Spring Boot aggregation backend, Redis for low-latency cache/state, and exchange/public-data collectors.

```mermaid
flowchart LR
  UI["Next.js App Router Dashboard"] <--> WS["STOMP WebSocket /topic/metrics"]
  UI --> REST["REST snapshot /api/metrics/snapshot"]
  WS <--> BE["Spring Boot Aggregator"]
  REST --> BE
  BE <--> RDS["Redis cache + rolling series"]
  BE --> BIN["Binance Futures REST + WS"]
  BE --> BYB["Bybit V5 REST + WS"]
  BE --> CG["Coinglass API optional"]
  BE --> FNG["Alternative.me Fear & Greed"]
```

### Data Flow

1. Backend collectors poll or subscribe to exchange feeds for BTCUSDT, ETHUSDT, and SOLUSDT.
2. Raw exchange payloads are normalized into one `MarketMetric` model.
3. Redis stores the latest metric per asset plus rolling time series.
4. `MetricsPublisher` broadcasts compact dashboard frames over WebSocket.
5. Next.js uses an initial REST snapshot, then keeps state fresh from WebSocket updates.

## Key API Integrations

- Binance USD-M Futures:
  - Funding: `GET /fapi/v1/fundingRate`
  - Open Interest: `GET /fapi/v1/openInterest`
  - Liquidations: `<symbol>@forceOrder` WebSocket stream
- Bybit V5:
  - Funding history, open interest, liquidation streams as secondary source.
- Alternative.me:
  - Fear & Greed Index: `GET https://api.alternative.me/fng/?limit=1`
- Coinglass:
  - Optional premium source for cross-exchange OI, funding, and liquidation aggregation.

## Cache Design

Redis keys:

- `quant:latest:{asset}`: latest normalized market metric hash.
- `quant:series:{asset}`: rolling list of recent metric frames.
- `quant:fng:latest`: latest Fear & Greed payload.
- `quant:ratelimit:{provider}`: short TTL counters for collector backoff.

The starter uses Redis through Spring Data Redis. In development, the backend falls back to in-memory state if Redis is unavailable.

## Suggested Folder Structure

```text
.
├── backend
│   ├── pom.xml
│   └── src/main/java/com/quant/dashboard
│       ├── config
│       ├── controller
│       ├── market
│       ├── model
│       └── service
├── frontend
│   ├── app
│   ├── components
│   ├── lib
│   └── package.json
├── docker-compose.yml
└── README.md
```

## Recommended Libraries

- Frontend: Next.js App Router, TailwindCSS, Recharts, lucide-react, SockJS, STOMP.js.
- Backend: Spring Boot WebSocket, Spring WebFlux `WebClient`, Spring Data Redis, Resilience4j.
- Infra: Redis, Docker Compose, Vercel for frontend, Fly.io/Render/AWS ECS for backend.

## Local Development

```bash
docker compose up --build
```

Then open:

- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8080/api/metrics/snapshot`
- Redis: `localhost:6379`

For running services manually:

```bash
docker compose up redis
cd backend && mvn spring-boot:run
cd frontend && npm install && npm run dev
```

Frontend defaults:

- `NEXT_PUBLIC_WS_URL=http://localhost:8080/ws`
- `NEXT_PUBLIC_API_URL=http://localhost:8080`

Backend defaults:

- `REDIS_URL=redis://localhost:6379`
- `COINGLASS_API_KEY=` optional

## Deployment Setup

- Frontend: deploy `frontend/` to Vercel and set `NEXT_PUBLIC_WS_URL` to the backend WebSocket endpoint.
- Backend: package Spring Boot as a Docker image and deploy to a cloud VM/container platform with WebSocket support.
- Redis: use managed Redis with eviction disabled for latest keys and capped rolling lists.
- Observability: add Micrometer/Prometheus metrics for provider latency, dropped frames, cache hit rate, and WebSocket subscribers.
