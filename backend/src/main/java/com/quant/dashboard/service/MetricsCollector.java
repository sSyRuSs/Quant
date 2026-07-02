package com.quant.dashboard.service;

import com.quant.dashboard.market.BinanceClient;
import com.quant.dashboard.market.FearGreedClient;
import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.MarketMetric;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class MetricsCollector {
  private final BinanceClient binanceClient;
  private final FearGreedClient fearGreedClient;
  private final MarketStateStore store;
  private final SourceHealthService healthService;
  private final AssetConfigService assetConfigService;
  private final FundingRateDeltaService fundingDeltaService;
  private final LiquidationWindowTracker liquidationWindowTracker;
  private final Map<Asset, BigDecimal> previousMark = new EnumMap<>(Asset.class);
  private final Map<Asset, BigDecimal> volatility = new EnumMap<>(Asset.class);

  public MetricsCollector(
      BinanceClient binanceClient,
      FearGreedClient fearGreedClient,
      MarketStateStore store,
      SourceHealthService healthService,
      AssetConfigService assetConfigService,
      FundingRateDeltaService fundingDeltaService,
      LiquidationWindowTracker liquidationWindowTracker) {
    this.binanceClient = binanceClient;
    this.fearGreedClient = fearGreedClient;
    this.store = store;
    this.healthService = healthService;
    this.assetConfigService = assetConfigService;
    this.fundingDeltaService = fundingDeltaService;
    this.liquidationWindowTracker = liquidationWindowTracker;
  }

  @Scheduled(fixedRate = 5_000, initialDelay = 1_000)
  public void collect() {
    FearGreedClient.FearGreedValue fearGreed = fearGreedClient.latest();
    healthService.markHealthy("fear-greed", "latest sentiment checked");

    Map<Asset, BigDecimal> indexPrices = binanceClient.fetchIndexPrices();

    for (Asset asset : assetConfigService.enabledAssets()) {
      MarketMetric current = store.latest(asset);
      BigDecimal markPrice = binanceClient.markPrice(asset);
      BigDecimal realizedVol = updateVolatility(asset, markPrice);
      BigDecimal fundingRate = binanceClient.latestFundingRate(asset);
      BigDecimal fundingDelta = fundingDeltaService.calculateDelta(asset, fundingRate);
      BigDecimal imbalanceRatio = liquidationWindowTracker.calculateImbalanceRatio(asset);
      BigDecimal basisBps = calculateBasis(markPrice, indexPrices.get(asset));
      healthService.markHealthy("binance-rest", "latest market metrics checked");

      MarketMetric next = new MarketMetric(
          asset,
          fundingRate,
          fundingDelta,
          binanceClient.openInterest(asset),
          current.longLiquidationsUsd(),
          current.shortLiquidationsUsd(),
          imbalanceRatio,
          fearGreed.value(),
          fearGreed.classification(),
          realizedVol,
          markPrice,
          basisBps,
          Instant.now());
      store.save(next);
    }
  }

  private BigDecimal calculateBasis(BigDecimal markPrice, BigDecimal indexPrice) {
    if (indexPrice == null || indexPrice.compareTo(BigDecimal.ZERO) == 0) {
      return BigDecimal.ZERO;
    }
    return markPrice.subtract(indexPrice)
        .divide(indexPrice, 8, RoundingMode.HALF_UP)
        .multiply(BigDecimal.valueOf(10000));
  }

  private BigDecimal updateVolatility(Asset asset, BigDecimal markPrice) {
    BigDecimal previous = previousMark.put(asset, markPrice);
    if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0 || markPrice.compareTo(BigDecimal.ZERO) == 0) {
      return volatility.getOrDefault(asset, BigDecimal.ZERO);
    }

    BigDecimal move = markPrice.subtract(previous).abs()
        .divide(previous, 8, RoundingMode.HALF_UP)
        .multiply(BigDecimal.valueOf(100));
    BigDecimal smoothed = volatility.getOrDefault(asset, move)
        .multiply(BigDecimal.valueOf(0.85))
        .add(move.multiply(BigDecimal.valueOf(0.15)));
    volatility.put(asset, smoothed);
    return smoothed;
  }
}
