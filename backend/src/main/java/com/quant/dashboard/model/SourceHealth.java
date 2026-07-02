package com.quant.dashboard.model;

import java.time.Instant;

public record SourceHealth(
    String source,
    boolean healthy,
    String status,
    Instant checkedAt
) {
}
