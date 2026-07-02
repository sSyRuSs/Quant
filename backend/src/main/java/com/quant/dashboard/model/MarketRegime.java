package com.quant.dashboard.model;

public enum MarketRegime {
    RISK_ON("Risk On 🟢", "Bullish conditions: high funding, positive basis, balanced liquidations, strong sentiment"),
    RISK_OFF("Risk Off 🔴", "Bearish conditions: negative funding or sentiment, fear dominant"),
    SQUEEZE("Short Squeeze Risk ⚠️",
            "Short squeeze imminent: funding acceleration, long liquidation dominance, extreme basis"),
    DISTRIBUTION("Distribution Phase 🟣", "Smart money exiting: declining open interest with stable price"),
    CHOPPY("Choppy Market ⚪", "No clear trend: conflicting signals or neutral conditions");

    private final String label;
    private final String description;

    MarketRegime(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }
}
