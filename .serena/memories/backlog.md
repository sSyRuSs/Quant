# Feature Backlog

## ✅ Option B: Liquidation Heatmap — DONE (session/checkpoint #7)

## ✅ Option C: Divergence Scanner — DONE (session/checkpoint #8)
Detect when BTC and ETH/SOL diverge — one moves strongly but other doesn't follow. Divergence is leading indicator for reversal or alt-season.

**Formula:**
```
price_divergence = correlation(BTC_return, ETH_return, window=1h) < 0.3
                   AND abs(BTC_return - ETH_return) > 2%
```

**Signal:** `PRICE_DIVERGENCE` (e.g., BTCUSDT vs ETHUSDT) — potential alt-season setup

**Backend:** Add `PRICE_DIVERGENCE` to `SignalType`, new `DivergenceScannerService` using existing `CorrelationService`

**Frontend:** Divergence score card + historical divergence timeline in new component `divergence-panel.tsx`
