package com.quant.dashboard.model;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertRule(
    String id,
    Asset asset,
    SignalType type,
    AlertOperator operator,
    BigDecimal threshold,
    boolean enabled,
    SignalSeverity severity,
    Instant updatedAt
) {
}
