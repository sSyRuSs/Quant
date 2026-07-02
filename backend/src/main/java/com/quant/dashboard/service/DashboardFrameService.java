package com.quant.dashboard.service;

import com.quant.dashboard.model.DashboardFrame;
import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.model.MarketSignal;
import com.quant.dashboard.model.CorrelationMatrix;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class DashboardFrameService {
  private final MarketStateStore store;
  private final MarketSignalService signalService;
  private final SourceHealthService healthService;
  private final AssetConfigService assetConfigService;
  private final CorrelationService correlationService;
  private final MarketRegimeService regimeService;
  private final DivergenceScannerService divergenceScannerService;

  public DashboardFrameService(
      MarketStateStore store,
      MarketSignalService signalService,
      SourceHealthService healthService,
      AssetConfigService assetConfigService,
      CorrelationService correlationService,
      MarketRegimeService regimeService,
      DivergenceScannerService divergenceScannerService) {
    this.store = store;
    this.signalService = signalService;
    this.healthService = healthService;
    this.assetConfigService = assetConfigService;
    this.correlationService = correlationService;
    this.regimeService = regimeService;
    this.divergenceScannerService = divergenceScannerService;
  }

  public DashboardFrame snapshot() {
    List<Asset> enabledAssets = assetConfigService.enabledAssets();
    List<MarketMetric> metrics = enabledAssets.stream().map(store::latest).toList();
    Map<Asset, List<MarketMetric>> series = store.seriesByAsset(enabledAssets, 60);
    CorrelationMatrix correlationMatrix = correlationService.calculate("1h");
    return new DashboardFrame(metrics, signalService.evaluate(metrics, series), healthService.currentWithDefaults(),
        Instant.now(), correlationMatrix, regimeService.detect(metrics), divergenceScannerService.scan());
  }

  public List<MarketSignal> signals() {
    List<Asset> enabledAssets = assetConfigService.enabledAssets();
    List<MarketMetric> metrics = enabledAssets.stream().map(store::latest).toList();
    return signalService.evaluate(metrics, store.seriesByAsset(enabledAssets, 60));
  }
}
