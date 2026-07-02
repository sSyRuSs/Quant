package com.quant.dashboard.model;

import java.util.Map;

public record RegimeSnapshot(
        MarketRegime regime,
        String label,
        String description,
        Map<String, String> signals,
        long detectedAt) {
    public static RegimeSnapshot of(MarketRegime regime, Map<String, String> signals) {
        return new RegimeSnapshot(regime, regime.label(), regime.description(), signals, System.currentTimeMillis());
    }
}
