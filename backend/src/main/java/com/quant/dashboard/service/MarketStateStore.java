package com.quant.dashboard.service;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.LiquidationSide;
import com.quant.dashboard.model.MarketMetric;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class MarketStateStore {
  private static final String LATEST_KEY = "quant:latest:";
  private static final String SERIES_KEY = "quant:series:";
  private static final int SERIES_LIMIT = 360;

  private final RedisTemplate<String, MarketMetric> redisTemplate;
  private final SourceHealthService healthService;
  private final LiquidationWindowTracker liquidationWindowTracker;
  private final Map<Asset, MarketMetric> memory = new EnumMap<>(Asset.class);
  private final Map<Asset, LinkedList<MarketMetric>> memorySeries = new EnumMap<>(Asset.class);

  public MarketStateStore(
      @Qualifier("marketMetricRedisTemplate") RedisTemplate<String, MarketMetric> redisTemplate,
      SourceHealthService healthService,
      LiquidationWindowTracker liquidationWindowTracker) {
    this.redisTemplate = redisTemplate;
    this.healthService = healthService;
    this.liquidationWindowTracker = liquidationWindowTracker;
    for (Asset asset : Asset.values()) {
      MarketMetric seed = MarketMetric.seed(asset);
      memory.put(asset, seed);
      memorySeries.put(asset, new LinkedList<>(List.of(seed)));
    }
  }

  public void save(MarketMetric metric) {
    memory.put(metric.asset(), metric);
    LinkedList<MarketMetric> localSeries = memorySeries.computeIfAbsent(metric.asset(), (asset) -> new LinkedList<>());
    localSeries.addFirst(metric);
    while (localSeries.size() > SERIES_LIMIT) {
      localSeries.removeLast();
    }
    try {
      redisTemplate.opsForValue().set(LATEST_KEY + metric.asset().name(), metric, Duration.ofMinutes(10));
      redisTemplate.opsForList().leftPush(SERIES_KEY + metric.asset().name(), metric);
      redisTemplate.opsForList().trim(SERIES_KEY + metric.asset().name(), 0, SERIES_LIMIT - 1);
      healthService.markHealthy("redis", "latest metric cached");
    } catch (RuntimeException ignored) {
      healthService.markDegraded("redis", "using in-memory fallback");
      // Redis should not stop the live stream in local development.
    }
  }

  public void addLiquidation(Asset asset, LiquidationSide side, BigDecimal amountUsd) {
    liquidationWindowTracker.recordLiquidation(asset, side, amountUsd);

    MarketMetric current = latest(asset);
    BigDecimal longLiquidations = current.longLiquidationsUsd();
    BigDecimal shortLiquidations = current.shortLiquidationsUsd();

    if (side == LiquidationSide.LONG) {
      longLiquidations = longLiquidations.add(amountUsd);
    } else {
      shortLiquidations = shortLiquidations.add(amountUsd);
    }

    save(new MarketMetric(
        asset,
        current.fundingRate(),
        current.fundingRateDelta(),
        current.openInterest(),
        longLiquidations,
        shortLiquidations,
        current.liquidationImbalanceRatio(),
        current.fearGreedValue(),
        current.fearGreedClassification(),
        current.realizedVolatility(),
        current.markPrice(),
        current.basisBps(),
        Instant.now()));
  }

  public List<MarketMetric> latest() {
    List<MarketMetric> metrics = new ArrayList<>();
    for (Asset asset : Asset.values()) {
      metrics.add(latest(asset));
    }
    return metrics;
  }

  public List<MarketMetric> series(Asset asset, int limit) {
    int safeLimit = Math.max(1, Math.min(limit, SERIES_LIMIT));
    try {
      List<MarketMetric> cached = redisTemplate.opsForList().range(SERIES_KEY + asset.name(), 0, safeLimit - 1);
      if (cached != null && !cached.isEmpty()) {
        healthService.markHealthy("redis", "series loaded");
        return cached.stream()
            .sorted(Comparator.comparing(MarketMetric::updatedAt))
            .toList();
      }
    } catch (RuntimeException ignored) {
      healthService.markDegraded("redis", "using in-memory fallback");
    }
    return memorySeries.getOrDefault(asset, new LinkedList<>()).stream()
        .limit(safeLimit)
        .sorted(Comparator.comparing(MarketMetric::updatedAt))
        .toList();
  }

  public Map<Asset, List<MarketMetric>> seriesByAsset(List<Asset> assets, int limit) {
    Map<Asset, List<MarketMetric>> series = new EnumMap<>(Asset.class);
    for (Asset asset : assets) {
      series.put(asset, series(asset, limit));
    }
    return series;
  }

  public MarketMetric latest(Asset asset) {
    try {
      MarketMetric cached = redisTemplate.opsForValue().get(LATEST_KEY + asset.name());
      if (cached != null) {
        memory.put(asset, cached);
        healthService.markHealthy("redis", "latest metric loaded");
        return cached;
      }
    } catch (RuntimeException ignored) {
      healthService.markDegraded("redis", "using in-memory fallback");
      // Use in-memory fallback when Redis is unavailable.
    }
    return memory.get(asset);
  }
}
