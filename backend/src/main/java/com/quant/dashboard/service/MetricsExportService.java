package com.quant.dashboard.service;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.MarketMetric;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class MetricsExportService {
    private static final int DEFAULT_MAX_POINTS = 360;

    private final MarketStateStore store;

    public MetricsExportService(MarketStateStore store) {
        this.store = store;
    }

    public List<MarketMetric> getHistory(String symbol, int maxPoints) {
        Asset asset = Asset.fromSymbol(symbol);
        int limit = maxPoints > 0 ? Math.min(maxPoints, DEFAULT_MAX_POINTS) : DEFAULT_MAX_POINTS;
        return store.series(asset, limit);
    }
}
