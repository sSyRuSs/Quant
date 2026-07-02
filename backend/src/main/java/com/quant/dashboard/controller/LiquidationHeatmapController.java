package com.quant.dashboard.controller;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.LiquidationZone;
import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.service.LiquidationHeatmapService;
import com.quant.dashboard.service.MarketStateStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/liquidation-heatmap")
public class LiquidationHeatmapController {
    private final LiquidationHeatmapService heatmapService;
    private final MarketStateStore stateStore;

    public LiquidationHeatmapController(
            LiquidationHeatmapService heatmapService,
            MarketStateStore stateStore) {
        this.heatmapService = heatmapService;
        this.stateStore = stateStore;
    }

    @GetMapping
    public List<LiquidationZone> getHeatmap(@RequestParam String symbol) {
        Asset asset = parseAsset(symbol);
        MarketMetric metric = stateStore.latest(asset);
        return heatmapService.compute(metric);
    }

    private Asset parseAsset(String symbol) {
        return switch (symbol.toUpperCase()) {
            case "BTCUSDT" -> Asset.BTC;
            case "ETHUSDT" -> Asset.ETH;
            case "SOLUSDT" -> Asset.SOL;
            default -> throw new IllegalArgumentException("Invalid symbol: " + symbol);
        };
    }
}
