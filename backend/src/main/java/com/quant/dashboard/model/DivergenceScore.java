package com.quant.dashboard.model;

public record DivergenceScore(
        String baseAsset,
        String compareAsset,
        double correlation,
        double returnDiffPct,
        boolean isDiverging,
        String direction,
        long computedAt) {
}
