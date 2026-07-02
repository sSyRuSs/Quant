package com.quant.dashboard.model;

import java.math.BigDecimal;
import java.time.Instant;

public record BacktestEvent(
    Instant timestamp,
    SignalType type,
    SignalSeverity severity,
    BigDecimal value,
    BigDecimal threshold
) {
}
