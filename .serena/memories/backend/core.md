# Backend Core

Spring Boot 3.3.5 / Java 21 service at `backend/`.

## Package structure (`com.quant.dashboard`)
- `config/` — `CorsConfig`, `RedisConfig`, `WebClientConfig`, `WebSocketConfig`
- `controller/` — `AlertRuleController`, `AssetController`, `BacktestController`, `MetricsController`, `CorrelationController`, `MetricsExportController`, `RegimeController`, `LiquidationHeatmapController`, `DivergenceController`
- `market/` — `BinanceClient` (funding, OI, mark/index prices), `BinanceLiquidationStream`, `FearGreedClient`
- `model/` — `MarketMetric`, `MarketSignal`, `AlertRule`, `Asset`, `DashboardFrame`, `CorrelationMatrix`, etc.
- `service/` — `MarketSignalService`, `MarketStateStore`, `MetricsCollector`, `MetricsPublisher`, `AlertRuleService`, `AssetConfigService`, `BacktestService`, `DashboardFrameService`, `SourceHealthService`, `FundingRateDeltaService`, `LiquidationWindowTracker`, `CorrelationService`, `MarketRegimeService`, `MetricsExportService`, `LiquidationHeatmapService`, `DivergenceScannerService`

## Signal Types (SignalType enum)
- `FUNDING_RATE_ACCELERATION` — funding rate delta >±0.01%/hour; delta stored in `MarketMetric.fundingRateDelta`
- `LIQUIDATION_CASCADE_RISK` — long/short liq ratio >5:1 in 15-min window; `MarketMetric.liquidationImbalanceRatio`
- `BASIS_EXTREME` — mark-to-index basis >±50 bps; `MarketMetric.basisBps`; BinanceClient fetches `/fapi/v1/premiumIndex`
- `PRICE_DIVERGENCE` — BTC vs ETH/SOL correlation <0.3 AND return diff >1.5% in 1h window; `DivergenceScannerService`

## Key invariants
- Redis is the shared state store (Spring Data Redis); host/port via env vars
- WebSocket endpoint: `/ws` (STOMP); CORS allowed origins from `quant.allowed-origins`
- `quant.symbols` configures tracked pairs (default: BTCUSDT,ETHUSDT,SOLUSDT)
- Actuator exposes `health`, `info`, `metrics` endpoints
- Resilience4j used for circuit-breaking external calls
- `CorrelationService`: Pearson correlation on log returns, Redis cache 60s TTL, REST at `GET /api/correlation?window=1h|4h|24h`
- New `MarketMetric` fields default to `BigDecimal.ZERO` — backward compatible
