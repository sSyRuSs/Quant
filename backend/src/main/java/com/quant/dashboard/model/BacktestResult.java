package com.quant.dashboard.model;

import java.util.List;

public record BacktestResult(
    Asset asset,
    int triggerCount,
    SignalSeverity maxSeverity,
    List<BacktestEvent> events
) {
}
