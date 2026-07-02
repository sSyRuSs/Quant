package com.quant.dashboard.model;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketSignal(
    Asset asset,
    SignalType type,
    SignalSeverity severity,
    String message,
    BigDecimal value,
    BigDecimal threshold,
    BigDecimal baseline,
    Integer windowSeconds,
    Instant createdAt
) {
  public MarketSignal(
      Asset asset,
      SignalType type,
      SignalSeverity severity,
      String message,
      BigDecimal value,
      BigDecimal threshold,
      Instant createdAt
  ) {
    this(asset, type, severity, message, value, threshold, null, null, createdAt);
  }
}
