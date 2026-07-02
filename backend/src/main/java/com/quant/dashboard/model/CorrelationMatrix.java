package com.quant.dashboard.model;

import java.util.Map;

public record CorrelationMatrix(
        String window,
        Map<String, Map<String, Double>> correlations,
        int sampleSize,
        long computedAt) {
}
