package com.quant.dashboard.service;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.CorrelationMatrix;
import com.quant.dashboard.model.MarketMetric;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class CorrelationService {
  private static final String CACHE_KEY_PREFIX = "quant:correlation:";
  private static final Duration CACHE_TTL = Duration.ofSeconds(60);

  private final MarketStateStore stateStore;
  private final StringRedisTemplate stringRedis;

  public CorrelationService(MarketStateStore stateStore, StringRedisTemplate stringRedis) {
    this.stateStore = stateStore;
    this.stringRedis = stringRedis;
  }

  public CorrelationMatrix calculate(String window) {
    String cacheKey = CACHE_KEY_PREFIX + window;

    // Try cache first
    try {
      String cached = stringRedis.opsForValue().get(cacheKey);
      if (cached != null) {
        return deserializeFromCache(cached);
      }
    } catch (RuntimeException ignored) {
      // Proceed to compute if cache fails
    }

    int limit = parseWindowToLimit(window);
    Map<Asset, List<Double>> logReturns = new EnumMap<>(Asset.class);
    int minSize = Integer.MAX_VALUE;

    // Calculate log returns for each asset
    for (Asset asset : Asset.values()) {
      List<MarketMetric> series = stateStore.series(asset, limit);
      List<Double> returns = calculateLogReturns(series);
      logReturns.put(asset, returns);
      minSize = Math.min(minSize, returns.size());
    }

    // Align all series to the minimum size
    for (Asset asset : Asset.values()) {
      List<Double> returns = logReturns.get(asset);
      if (returns.size() > minSize) {
        logReturns.put(asset, returns.subList(0, minSize));
      }
    }

    // Compute pairwise correlations
    Map<String, Map<String, Double>> correlations = new HashMap<>();
    Asset[] assets = Asset.values();

    for (Asset assetA : assets) {
      Map<String, Double> row = new HashMap<>();
      for (Asset assetB : assets) {
        double corr = pearsonCorrelation(logReturns.get(assetA), logReturns.get(assetB));
        row.put(assetB.name(), corr);
      }
      correlations.put(assetA.name(), row);
    }

    CorrelationMatrix matrix = new CorrelationMatrix(window, correlations, minSize, Instant.now().toEpochMilli());

    // Cache the result
    try {
      stringRedis.opsForValue().set(cacheKey, serializeForCache(matrix), CACHE_TTL);
    } catch (RuntimeException ignored) {
      // Cache failure should not break the computation
    }

    return matrix;
  }

  private List<Double> calculateLogReturns(List<MarketMetric> series) {
    List<Double> returns = new ArrayList<>();
    for (int i = 1; i < series.size(); i++) {
      BigDecimal pricePrev = series.get(i - 1).markPrice();
      BigDecimal priceCurr = series.get(i).markPrice();

      if (pricePrev.compareTo(BigDecimal.ZERO) > 0 && priceCurr.compareTo(BigDecimal.ZERO) > 0) {
        double logReturn = Math.log(priceCurr.doubleValue() / pricePrev.doubleValue());
        returns.add(logReturn);
      }
    }
    return returns;
  }

  private double pearsonCorrelation(List<Double> x, List<Double> y) {
    if (x.size() != y.size() || x.isEmpty()) {
      return 0.0;
    }

    int n = x.size();
    double sumX = 0.0;
    double sumY = 0.0;
    double sumXY = 0.0;
    double sumX2 = 0.0;
    double sumY2 = 0.0;

    for (int i = 0; i < n; i++) {
      double xi = x.get(i);
      double yi = y.get(i);
      sumX += xi;
      sumY += yi;
      sumXY += xi * yi;
      sumX2 += xi * xi;
      sumY2 += yi * yi;
    }

    double numerator = n * sumXY - sumX * sumY;
    double denominator = Math.sqrt((n * sumX2 - sumX * sumX) * (n * sumY2 - sumY * sumY));

    if (Math.abs(denominator) < 1e-10) {
      return 0.0;
    }

    return numerator / denominator;
  }

  private int parseWindowToLimit(String window) {
    return switch (window) {
      case "1h" -> 60;
      case "4h" -> 240;
      case "24h" -> 360;
      default -> 60;
    };
  }

  private String serializeForCache(CorrelationMatrix matrix) {
    // Simple JSON-like serialization
    StringBuilder sb = new StringBuilder();
    sb.append(matrix.window()).append("|");
    sb.append(matrix.sampleSize()).append("|");
    sb.append(matrix.computedAt()).append("|");

    for (Map.Entry<String, Map<String, Double>> entry : matrix.correlations().entrySet()) {
      sb.append(entry.getKey()).append(":");
      for (Map.Entry<String, Double> inner : entry.getValue().entrySet()) {
        sb.append(inner.getKey()).append("=").append(inner.getValue()).append(",");
      }
      sb.append(";");
    }

    return sb.toString();
  }

  private CorrelationMatrix deserializeFromCache(String cached) {
    String[] parts = cached.split("\\|");
    String window = parts[0];
    int sampleSize = Integer.parseInt(parts[1]);
    long computedAt = Long.parseLong(parts[2]);

    Map<String, Map<String, Double>> correlations = new HashMap<>();
    String[] rows = parts[3].split(";");

    for (String row : rows) {
      if (row.isEmpty())
        continue;
      String[] rowParts = row.split(":");
      String asset = rowParts[0];
      Map<String, Double> innerMap = new HashMap<>();

      String[] pairs = rowParts[1].split(",");
      for (String pair : pairs) {
        if (pair.isEmpty())
          continue;
        String[] kv = pair.split("=");
        innerMap.put(kv[0], Double.parseDouble(kv[1]));
      }

      correlations.put(asset, innerMap);
    }

    return new CorrelationMatrix(window, correlations, sampleSize, computedAt);
  }
}
