package com.quant.dashboard.service;

import com.quant.dashboard.model.LiquidationZone;
import com.quant.dashboard.model.MarketMetric;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class LiquidationHeatmapService {
    private static final String CACHE_KEY_PREFIX = "quant:liq-heatmap:";
    private static final double[] OFFSETS_PCT = { 0.5, 1.0, 2.0, 3.0, 5.0, 8.0, 10.0 };

    private final RedisTemplate<String, Object> redisTemplate;

    public LiquidationHeatmapService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public List<LiquidationZone> compute(MarketMetric metric) {
        String cacheKey = CACHE_KEY_PREFIX + metric.asset().symbol();

        // Try cache first
        try {
            Object cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached instanceof List<?> list) {
                if (!list.isEmpty() && list.get(0) instanceof LiquidationZone) {
                    @SuppressWarnings("unchecked")
                    List<LiquidationZone> zones = (List<LiquidationZone>) list;
                    return zones;
                }
            }
        } catch (RuntimeException ignored) {
            // Proceed to compute if cache fails
        }

        double markPrice = metric.markPrice().doubleValue();
        if (markPrice <= 0) {
            return List.of();
        }

        double openInterest = metric.openInterest().doubleValue();
        double longLiqPressure = metric.longLiquidationsUsd().doubleValue();
        double shortLiqPressure = metric.shortLiquidationsUsd().doubleValue();

        List<LiquidationZone> zones = new ArrayList<>();
        double maxRawIntensity = 0.0;

        // Generate zones below current price (LONG liquidations)
        for (double offsetPct : OFFSETS_PCT) {
            double price = markPrice * (1.0 - offsetPct / 100.0);
            double distanceWeight = 1.0 / offsetPct;
            double rawIntensity = openInterest * distanceWeight * (1.0 + longLiqPressure / 1_000_000.0);
            zones.add(new LiquidationZone(price, rawIntensity, "LONG", metric.asset().symbol()));
            maxRawIntensity = Math.max(maxRawIntensity, rawIntensity);
        }

        // Generate zones above current price (SHORT liquidations)
        for (double offsetPct : OFFSETS_PCT) {
            double price = markPrice * (1.0 + offsetPct / 100.0);
            double distanceWeight = 1.0 / offsetPct;
            double rawIntensity = openInterest * distanceWeight * (1.0 + shortLiqPressure / 1_000_000.0);
            zones.add(new LiquidationZone(price, rawIntensity, "SHORT", metric.asset().symbol()));
            maxRawIntensity = Math.max(maxRawIntensity, rawIntensity);
        }

        // Normalize intensities to [0, 1]
        final double maxIntensity = maxRawIntensity > 0 ? maxRawIntensity : 1.0;
        List<LiquidationZone> normalizedZones = zones.stream()
                .map(z -> new LiquidationZone(z.price(), z.intensity() / maxIntensity, z.side(), z.symbol()))
                .sorted((a, b) -> Double.compare(a.price(), b.price()))
                .toList();

        // Cache the result
        try {
            redisTemplate.opsForValue().set(cacheKey, normalizedZones, Duration.ofSeconds(30));
        } catch (RuntimeException ignored) {
            // Cache failure should not break the computation
        }

        return normalizedZones;
    }
}
