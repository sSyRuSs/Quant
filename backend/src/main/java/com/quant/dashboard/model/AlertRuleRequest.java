package com.quant.dashboard.model;

import java.math.BigDecimal;

public record AlertRuleRequest(
    Asset asset,
    SignalType type,
    AlertOperator operator,
    BigDecimal threshold,
    Boolean enabled,
    SignalSeverity severity
) {
}
