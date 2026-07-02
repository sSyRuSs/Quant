package com.quant.dashboard.model;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketMetric(
    Asset asset,
    BigDecimal fundingRate,
    BigDecimal fundingRateDelta,
    BigDecimal openInterest,
    BigDecimal longLiquidationsUsd,
    BigDecimal shortLiquidationsUsd,
    BigDecimal liquidationImbalanceRatio,
    int fearGreedValue,
    String fearGreedClassification,
    BigDecimal realizedVolatility,
    BigDecimal markPrice,
    BigDecimal basisBps,
    Instant updatedAt) {
  public static MarketMetric seed(Asset asset) {
    return new MarketMetric(
        asset,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.ONE,
        50,
        "Neutral",
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        Instant.now());
  }
}
