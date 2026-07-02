package com.quant.dashboard.controller;

import com.quant.dashboard.model.DashboardFrame;
import com.quant.dashboard.model.MarketSignal;
import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.service.DashboardFrameService;
import com.quant.dashboard.service.MarketStateStore;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MetricsController {
  private final DashboardFrameService frameService;
  private final MarketStateStore store;

  public MetricsController(DashboardFrameService frameService, MarketStateStore store) {
    this.frameService = frameService;
    this.store = store;
  }

  @GetMapping("/api/metrics/snapshot")
  DashboardFrame snapshot() {
    return frameService.snapshot();
  }

  @GetMapping("/api/metrics/signals")
  List<MarketSignal> signals() {
    return frameService.signals();
  }

  @GetMapping("/api/metrics/series")
  List<MarketMetric> series(@RequestParam Asset asset, @RequestParam(defaultValue = "360") int limit) {
    return store.series(asset, limit);
  }
}
