package com.quant.dashboard.service;

import com.quant.dashboard.model.Asset;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class FundingRateDeltaService {
  private static final String KEY_PREFIX = "quant:funding-rate-snapshot:";
  private static final Duration TTL = Duration.ofHours(2);

  private final RedisTemplate<String, Object> redisTemplate;
  private final Map<Asset, FundingSnapshot> memoryFallback = new EnumMap<>(Asset.class);

  public FundingRateDeltaService(@Qualifier("objectRedisTemplate") RedisTemplate<String, Object> redisTemplate) {
    this.redisTemplate = redisTemplate;
  }

  public BigDecimal calculateDelta(Asset asset, BigDecimal currentRate) {
    FundingSnapshot previous = loadSnapshot(asset);
    if (previous == null) {
      saveSnapshot(asset, currentRate);
      return BigDecimal.ZERO;
    }

    long secondsElapsed = Duration.between(previous.timestamp, Instant.now()).getSeconds();
    if (secondsElapsed <= 0) {
      return BigDecimal.ZERO;
    }

    BigDecimal rateChange = currentRate.subtract(previous.rate);
    BigDecimal hoursElapsed = BigDecimal.valueOf(secondsElapsed).divide(BigDecimal.valueOf(3600), 8,
        RoundingMode.HALF_UP);
    BigDecimal deltaPerHour = rateChange.divide(hoursElapsed, 8, RoundingMode.HALF_UP);

    saveSnapshot(asset, currentRate);
    return deltaPerHour;
  }

  private void saveSnapshot(Asset asset, BigDecimal rate) {
    FundingSnapshot snapshot = new FundingSnapshot(rate, Instant.now());
    memoryFallback.put(asset, snapshot);
    try {
      redisTemplate.opsForValue().set(KEY_PREFIX + asset.name(), snapshot, TTL);
    } catch (RuntimeException ignored) {
      // Use in-memory fallback when Redis unavailable
    }
  }

  private FundingSnapshot loadSnapshot(Asset asset) {
    try {
      Object cached = redisTemplate.opsForValue().get(KEY_PREFIX + asset.name());
      if (cached instanceof FundingSnapshot snapshot) {
        memoryFallback.put(asset, snapshot);
        return snapshot;
      }
    } catch (RuntimeException ignored) {
      // Fall through to memory fallback
    }
    return memoryFallback.get(asset);
  }

  public record FundingSnapshot(BigDecimal rate, Instant timestamp) {
  }
}
