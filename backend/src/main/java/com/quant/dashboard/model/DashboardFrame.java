package com.quant.dashboard.model;

import java.time.Instant;
import java.util.List;

public record DashboardFrame(
                List<MarketMetric> metrics,
                List<MarketSignal> signals,
                List<SourceHealth> health,
                Instant serverTime,
                CorrelationMatrix correlationMatrix,
                RegimeSnapshot regime,
                List<DivergenceScore> divergenceScores) {
}
