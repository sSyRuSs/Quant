package com.quant.dashboard.service;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.LiquidationSide;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class LiquidationWindowTracker {
  private static final String KEY_PREFIX = "quant:liquidation-window:";
  private static final Duration WINDOW_SIZE = Duration.ofMinutes(15);
  private static final int MAX_ENTRIES = 200;

  private final RedisTemplate<String, Object> redisTemplate;
  private final Map<Asset, LinkedList<LiquidationEntry>> memoryFallback = new EnumMap<>(Asset.class);

  public LiquidationWindowTracker(@Qualifier("objectRedisTemplate") RedisTemplate<String, Object> redisTemplate) {
    this.redisTemplate = redisTemplate;
  }

  public void recordLiquidation(Asset asset, LiquidationSide side, BigDecimal amountUsd) {
    LiquidationEntry entry = new LiquidationEntry(side, amountUsd, Instant.now());
    LinkedList<LiquidationEntry> window = loadWindow(asset);

    window.addFirst(entry);
    cleanExpiredEntries(window);

    if (window.size() > MAX_ENTRIES) {
      window.removeLast();
    }

    saveWindow(asset, window);
  }

  public BigDecimal calculateImbalanceRatio(Asset asset) {
    LinkedList<LiquidationEntry> window = loadWindow(asset);
    cleanExpiredEntries(window);

    BigDecimal longTotal = BigDecimal.ZERO;
    BigDecimal shortTotal = BigDecimal.ZERO;

    for (LiquidationEntry entry : window) {
      if (entry.side == LiquidationSide.LONG) {
        longTotal = longTotal.add(entry.amountUsd);
      } else {
        shortTotal = shortTotal.add(entry.amountUsd);
      }
    }

    if (longTotal.compareTo(BigDecimal.ZERO) == 0 && shortTotal.compareTo(BigDecimal.ZERO) == 0) {
      return BigDecimal.ONE;
    }

    if (shortTotal.compareTo(BigDecimal.ZERO) == 0) {
      return new BigDecimal("999");
    }

    return longTotal.divide(shortTotal, 4, RoundingMode.HALF_UP);
  }

  private void cleanExpiredEntries(LinkedList<LiquidationEntry> window) {
    Instant cutoff = Instant.now().minus(WINDOW_SIZE);
    window.removeIf(entry -> entry.timestamp.isBefore(cutoff));
  }

  private LinkedList<LiquidationEntry> loadWindow(Asset asset) {
    try {
      Object cached = redisTemplate.opsForValue().get(KEY_PREFIX + asset.name());
      if (cached instanceof List<?> list) {
        LinkedList<LiquidationEntry> window = new LinkedList<>();
        for (Object item : list) {
          if (item instanceof LiquidationEntry entry) {
            window.add(entry);
          }
        }
        memoryFallback.put(asset, window);
        return window;
      }
    } catch (RuntimeException ignored) {
      // Fall through to memory fallback
    }
    return memoryFallback.computeIfAbsent(asset, k -> new LinkedList<>());
  }

  private void saveWindow(Asset asset, LinkedList<LiquidationEntry> window) {
    memoryFallback.put(asset, window);
    try {
      redisTemplate.opsForValue().set(KEY_PREFIX + asset.name(), new ArrayList<>(window), WINDOW_SIZE.multipliedBy(2));
    } catch (RuntimeException ignored) {
      // Use in-memory fallback when Redis unavailable
    }
  }

  public record LiquidationEntry(LiquidationSide side, BigDecimal amountUsd, Instant timestamp) {
  }
}
