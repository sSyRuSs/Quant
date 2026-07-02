package com.quant.dashboard.model;

import java.time.Instant;

public record BacktestRequest(
    Asset asset,
    AlertRuleRequest rule,
    Instant from,
    Instant to
) {
}
