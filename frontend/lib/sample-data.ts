import type { DashboardFrame } from "./types";

export const sampleFrame: DashboardFrame = {
  serverTime: new Date().toISOString(),
  signals: [
    {
      asset: "BTC",
      type: "FUNDING_EXTREME",
      severity: "WARNING",
      message: "Funding is above normal range",
      value: 0.00032,
      threshold: 0.0003,
      createdAt: new Date().toISOString()
    }
  ],
  health: [
    {
      source: "sample-data",
      healthy: false,
      status: "backend offline fallback",
      checkedAt: new Date().toISOString()
    }
  ],
  correlationMatrix: {
    window: "1h",
    sampleSize: 60,
    computedAt: Date.now(),
    correlations: {
      BTC: { BTC: 1, ETH: 0.87, SOL: 0.72 },
      ETH: { BTC: 0.87, ETH: 1, SOL: 0.78 },
      SOL: { BTC: 0.72, ETH: 0.78, SOL: 1 }
    }
  },
  regime: {
    regime: "CHOPPY",
    label: "Choppy Market ⚪",
    description: "No clear trend: conflicting signals or neutral conditions",
    signals: {
      avgFunding: "0.000057%",
      avgFundingDelta: "0.000007%/hr",
      avgBasis: "20.8bps",
      avgLiqImbalance: "1.11:1",
      avgSentiment: "54",
      trigger: "CHOPPY: no clear regime pattern"
    },
    detectedAt: Date.now()
  },
  metrics: [
    {
      asset: "BTC",
      fundingRate: 0.00012,
      fundingRateDelta: 0.00002,
      openInterest: 76230.15,
      longLiquidationsUsd: 1280000,
      shortLiquidationsUsd: 940000,
      liquidationImbalanceRatio: 1.36,
      fearGreedValue: 54,
      fearGreedClassification: "Neutral",
      realizedVolatility: 1.42,
      markPrice: 68420.5,
      basisBps: 12.3,
      updatedAt: new Date().toISOString()
    },
    {
      asset: "ETH",
      fundingRate: 0.00009,
      fundingRateDelta: -0.00001,
      openInterest: 412300.33,
      longLiquidationsUsd: 640000,
      shortLiquidationsUsd: 510000,
      liquidationImbalanceRatio: 1.25,
      fearGreedValue: 54,
      fearGreedClassification: "Neutral",
      realizedVolatility: 1.83,
      markPrice: 3620.7,
      basisBps: -8.5,
      updatedAt: new Date().toISOString()
    },
    {
      asset: "SOL",
      fundingRate: -0.00004,
      fundingRateDelta: -0.00003,
      openInterest: 983000.9,
      longLiquidationsUsd: 280000,
      shortLiquidationsUsd: 390000,
      liquidationImbalanceRatio: 0.72,
      fearGreedValue: 54,
      fearGreedClassification: "Neutral",
      realizedVolatility: 2.31,
      markPrice: 151.24,
      basisBps: 58.7,
      updatedAt: new Date().toISOString()
    }
  ],
  divergenceScores: [
    {
      baseAsset: "BTCUSDT",
      compareAsset: "ETHUSDT",
      correlation: 0.18,
      returnDiffPct: 3.2,
      isDiverging: true,
      direction: "BTC_LEADING",
      computedAt: Date.now()
    },
    {
      baseAsset: "BTCUSDT",
      compareAsset: "SOLUSDT",
      correlation: 0.82,
      returnDiffPct: 0.7,
      isDiverging: false,
      direction: "NONE",
      computedAt: Date.now()
    }
  ]
};
