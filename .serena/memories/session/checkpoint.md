# Session Checkpoint — 2026-07-02

## Features Implemented

### 1. Funding Rate Delta Alerts
- New service: `FundingRateDeltaService` — calculates rate-of-change per hour, Redis snapshots with 2h TTL
- New field: `MarketMetric.fundingRateDelta`
- New signal: `FUNDING_RATE_ACCELERATION` (threshold ±0.01%/hour, WARNING severity)
- Frontend: funding delta displayed in `metric-card.tsx` with ↑↓ arrows + color coding

### 2. Liquidation Cascade Risk
- New service: `LiquidationWindowTracker` — rolling 15-min window long/short liq per asset in Redis
- New field: `MarketMetric.liquidationImbalanceRatio`
- New signal: `LIQUIDATION_CASCADE_RISK` (ratio >5:1 or <1:5, CRITICAL severity)
- Frontend: `ImbalanceGauge` in `market-overview.tsx` with color-coded risk indicator

### 3. Mark-to-Index Basis Tracker
- Updated `BinanceClient.fetchIndexPrices()` — calls `/fapi/v1/premiumIndex`
- New field: `MarketMetric.basisBps` = `((mark - index) / index) * 10000`
- New signal: `BASIS_EXTREME` (>±50 bps, WARNING severity)
- Frontend: basis displayed in `metric-card.tsx` with green(discount)/red(premium) + ↗↘ arrows

### 4. Correlation Matrix Dashboard
- New service: `CorrelationService` — Pearson on log returns, Redis cache 60s TTL, windows 1h/4h/24h
- New model: `CorrelationMatrix` record
- New controller: `CorrelationController` — `GET /api/correlation?window=1h`
- Updated `DashboardFrame` + `DashboardFrameService` to include correlationMatrix
- Frontend: `correlation-heatmap.tsx` — color-coded heatmap (red=-1, white=0, green=+1)
- 8 unit tests added in `CorrelationServiceTest.java`; total 11 backend tests passing

## Bug Fixes
- React hydration error: added `suppressHydrationWarning` to server timestamp `<span>` in `page.tsx`

## Infrastructure / Config
- Created `.vscode/settings.json` with Serena MCP server config (`serena start-mcp-server`)
- Installed Serena via `uv tool install -p 3.13 serena-agent`
- Updated agent `.github/agents/quant-fullstack.agent.md` with `serena/*` wildcard tools

### 5. Historical Metric Export
- New service: `MetricsExportService` — reuses `MarketStateStore.series()`, capped at 360 points
- New controller: `MetricsExportController` — `GET /api/metrics/export?symbol=&format=json|csv`
- CSV: properly escaped, Content-Disposition header for browser download
- Frontend: Export section in `controls-panel.tsx` with asset dropdown, loading state, error display
- Symbol validation case-insensitive via `Asset.fromSymbol()`

### 6. Market Regime Detector
- New enum: `MarketRegime` (RISK_ON, RISK_OFF, SQUEEZE, DISTRIBUTION, CHOPPY)
- New record: `RegimeSnapshot` — regime + label + description + signals map + detectedAt
- New service: `MarketRegimeService` — aggregates cross-asset metrics, priority order: SQUEEZE > RISK_OFF > RISK_ON > DISTRIBUTION > CHOPPY, Redis cache 10s TTL
- New controller: `RegimeController` — `GET /api/regime`
- Updated: `DashboardFrame` + `DashboardFrameService` to include regime on every snapshot
- Frontend: `regime-badge.tsx` — color-coded badge (green/red/amber/purple/gray), pulsing dot for SQUEEZE, expandable signals section, rendered prominently below header in `page.tsx`

### 7. Liquidation Heatmap (Price Level)
- New record: `LiquidationZone` (price, intensity 0-1, side LONG/SHORT, symbol)
- New service: `LiquidationHeatmapService` — zones at ±0.5/1/2/3/5/8/10% from mark price, intensity = OI*(1/distance)*liqPressure, normalized [0,1], Redis cache 30s TTL
- New controller: `LiquidationHeatmapController` — `GET /api/liquidation-heatmap?symbol=BTCUSDT`
- Frontend: `liquidation-heatmap.tsx` — vertical price axis, horizontal intensity bars, green=LONG/red=SHORT, mark price highlighted, auto-refresh every 30s
- Integrated in `page.tsx` below correlation heatmap (BTC default)

### 8. Divergence Scanner
- New record: `DivergenceScore` (baseAsset, compareAsset, correlation, returnDiffPct, isDiverging, direction, computedAt as long)
- New service: `DivergenceScannerService` — Pearson on 1h log returns, diverging = correlation<0.3 AND diff>1.5%, directions: BTC_LEADING/ALT_LEADING/INVERSE/NONE, Redis cache 60s + history list (max 100)
- New signal: `PRICE_DIVERGENCE` added to `SignalType`
- New controller: `DivergenceController` — `GET /api/divergence` + `GET /api/divergence/history?limit=20`
- Updated: `DashboardFrame` + `DashboardFrameService` to include divergenceScores
- Frontend: `divergence-panel.tsx` — color-coded cards (green=aligned, amber=leading, red=inverse), placed after regime badge

## Validation (all passing)
- `mvn test` — 11 tests passed
- `npm run typecheck` + `npm run lint` + `npm run build` — all clean
