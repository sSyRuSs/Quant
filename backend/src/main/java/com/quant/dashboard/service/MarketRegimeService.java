package com.quant.dashboard.service;

import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.model.MarketRegime;
import com.quant.dashboard.model.RegimeSnapshot;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MarketRegimeService {
    private static final String CACHE_KEY = "quant:regime:current";
    private final RedisTemplate<String, Object> redisTemplate;

    public MarketRegimeService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public RegimeSnapshot detect(List<MarketMetric> metrics) {
        if (metrics.isEmpty()) {
            return RegimeSnapshot.of(MarketRegime.CHOPPY, Map.of("reason", "No market data"));
        }

        // Aggregate cross-asset view
        BigDecimal avgFundingRate = avg(metrics, MarketMetric::fundingRate);
        BigDecimal avgFundingDelta = avg(metrics, MarketMetric::fundingRateDelta);
        BigDecimal avgBasis = avg(metrics, MarketMetric::basisBps);
        BigDecimal avgLiqImbalance = avg(metrics, MarketMetric::liquidationImbalanceRatio);
        int avgSentiment = (int) metrics.stream().mapToInt(MarketMetric::fearGreedValue).average().orElse(50);
        BigDecimal totalOI = metrics.stream().map(MarketMetric::openInterest).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, String> signals = new HashMap<>();
        signals.put("avgFunding", formatPercent(avgFundingRate));
        signals.put("avgFundingDelta", formatPercent(avgFundingDelta) + "/hr");
        signals.put("avgBasis", avgBasis.setScale(1, RoundingMode.HALF_UP) + "bps");
        signals.put("avgLiqImbalance", avgLiqImbalance.setScale(2, RoundingMode.HALF_UP) + ":1");
        signals.put("avgSentiment", String.valueOf(avgSentiment));

        // Check SQUEEZE (highest priority)
        if (avgFundingDelta.compareTo(new BigDecimal("0.03")) > 0
                && avgLiqImbalance.compareTo(new BigDecimal("4.0")) > 0
                && avgBasis.compareTo(new BigDecimal("60")) > 0) {
            signals.put("trigger", "SQUEEZE: funding acceleration + liq imbalance + extreme basis");
            RegimeSnapshot snapshot = RegimeSnapshot.of(MarketRegime.SQUEEZE, signals);
            cache(snapshot);
            return snapshot;
        }

        // Check RISK_OFF
        if (avgFundingRate.compareTo(new BigDecimal("-0.02")) < 0
                || avgSentiment < 30
                || avgBasis.compareTo(new BigDecimal("-30")) < 0) {
            signals.put("trigger", "RISK_OFF: negative funding or fear sentiment or negative basis");
            RegimeSnapshot snapshot = RegimeSnapshot.of(MarketRegime.RISK_OFF, signals);
            cache(snapshot);
            return snapshot;
        }

        // Check RISK_ON
        if (avgFundingRate.compareTo(new BigDecimal("0.05")) > 0
                && avgBasis.compareTo(new BigDecimal("20")) > 0
                && avgLiqImbalance.compareTo(new BigDecimal("0.5")) >= 0
                && avgLiqImbalance.compareTo(new BigDecimal("2.0")) <= 0
                && avgSentiment > 60) {
            signals.put("trigger", "RISK_ON: high funding + positive basis + balanced liq + strong sentiment");
            RegimeSnapshot snapshot = RegimeSnapshot.of(MarketRegime.RISK_ON, signals);
            cache(snapshot);
            return snapshot;
        }

        // Check DISTRIBUTION (needs historical context - simplified for now)
        // Real implementation would compare current OI to recent peak
        if (totalOI.compareTo(BigDecimal.ZERO) > 0 && avgFundingRate.compareTo(new BigDecimal("0.03")) > 0) {
            // This is a simplified heuristic - proper implementation would track OI trend
            boolean oiDeclining = false; // TODO: implement OI trend tracking
            if (oiDeclining) {
                signals.put("trigger", "DISTRIBUTION: declining OI with stable price");
                RegimeSnapshot snapshot = RegimeSnapshot.of(MarketRegime.DISTRIBUTION, signals);
                cache(snapshot);
                return snapshot;
            }
        }

        // Default to CHOPPY
        signals.put("trigger", "CHOPPY: no clear regime pattern");
        RegimeSnapshot snapshot = RegimeSnapshot.of(MarketRegime.CHOPPY, signals);
        cache(snapshot);
        return snapshot;
    }

    private BigDecimal avg(List<MarketMetric> metrics, java.util.function.Function<MarketMetric, BigDecimal> getter) {
        return metrics.stream()
                .map(getter)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(metrics.size()), 6, RoundingMode.HALF_UP);
    }

    private String formatPercent(BigDecimal value) {
        return value.multiply(BigDecimal.valueOf(100))
                .setScale(3, RoundingMode.HALF_UP)
                .toPlainString() + "%";
    }

    private void cache(RegimeSnapshot snapshot) {
        redisTemplate.opsForValue().set(CACHE_KEY, snapshot, Duration.ofSeconds(10));
    }

    public RegimeSnapshot getCurrent() {
        Object value = redisTemplate.opsForValue().get(CACHE_KEY);
        if (value instanceof RegimeSnapshot snapshot)
            return snapshot;
        return null;
    }
}
