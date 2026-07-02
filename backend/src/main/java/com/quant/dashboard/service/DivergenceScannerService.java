package com.quant.dashboard.service;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.DivergenceScore;
import com.quant.dashboard.model.MarketMetric;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class DivergenceScannerService {
    private static final String CACHE_KEY = "quant:divergence:current";
    private static final String HISTORY_KEY = "quant:divergence:history";
    private static final Duration CACHE_TTL = Duration.ofSeconds(60);
    private static final int HISTORY_SIZE = 100;
    private static final int WINDOW_LIMIT = 60; // 1 hour
    private static final int MIN_DATA_POINTS = 10;
    private static final double CORRELATION_THRESHOLD = 0.3;
    private static final double RETURN_DIFF_THRESHOLD = 1.5;

    private final MarketStateStore stateStore;
    private final RedisTemplate<String, Object> redisTemplate;

    public DivergenceScannerService(
            MarketStateStore stateStore,
            @Qualifier("objectRedisTemplate") RedisTemplate<String, Object> redisTemplate) {
        this.stateStore = stateStore;
        this.redisTemplate = redisTemplate;
    }

    public List<DivergenceScore> scan() {
        long now = Instant.now().toEpochMilli();
        List<DivergenceScore> scores = new ArrayList<>();

        scores.add(comparePair(Asset.BTC, Asset.ETH, now));
        scores.add(comparePair(Asset.BTC, Asset.SOL, now));

        try {
            redisTemplate.opsForValue().set(CACHE_KEY, scores, CACHE_TTL);
            redisTemplate.opsForList().leftPush(HISTORY_KEY, scores);
            redisTemplate.opsForList().trim(HISTORY_KEY, 0, HISTORY_SIZE - 1);
        } catch (RuntimeException ignored) {
            // Cache failure should not break computation
        }

        return scores;
    }

    @SuppressWarnings("unchecked")
    public List<List<DivergenceScore>> history(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, HISTORY_SIZE));
        try {
            List<Object> cached = redisTemplate.opsForList().range(HISTORY_KEY, 0, safeLimit - 1);
            if (cached != null && !cached.isEmpty()) {
                return cached.stream()
                        .map(obj -> (List<DivergenceScore>) obj)
                        .toList();
            }
        } catch (RuntimeException ignored) {
            // Return empty on cache failure
        }
        return List.of();
    }

    private DivergenceScore comparePair(Asset base, Asset compare, long computedAt) {
        List<MarketMetric> baseSeries = stateStore.series(base, WINDOW_LIMIT);
        List<MarketMetric> compareSeries = stateStore.series(compare, WINDOW_LIMIT);

        if (baseSeries.size() < MIN_DATA_POINTS || compareSeries.size() < MIN_DATA_POINTS) {
            return emptyScore(base, compare, computedAt);
        }

        List<Double> baseLogReturns = calculateLogReturns(baseSeries);
        List<Double> compareLogReturns = calculateLogReturns(compareSeries);

        if (baseLogReturns.size() < MIN_DATA_POINTS || compareLogReturns.size() < MIN_DATA_POINTS) {
            return emptyScore(base, compare, computedAt);
        }

        int minSize = Math.min(baseLogReturns.size(), compareLogReturns.size());
        baseLogReturns = baseLogReturns.subList(0, minSize);
        compareLogReturns = compareLogReturns.subList(0, minSize);

        double correlation = pearsonCorrelation(baseLogReturns, compareLogReturns);
        double baseReturn = totalReturn(baseSeries);
        double compareReturn = totalReturn(compareSeries);
        double returnDiffPct = Math.abs(baseReturn - compareReturn);

        boolean isDiverging = correlation < CORRELATION_THRESHOLD && returnDiffPct > RETURN_DIFF_THRESHOLD;
        String direction = determineDirection(baseReturn, compareReturn, isDiverging);

        return new DivergenceScore(
                base.symbol(),
                compare.symbol(),
                correlation,
                returnDiffPct,
                isDiverging,
                direction,
                computedAt);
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

    private double totalReturn(List<MarketMetric> series) {
        if (series.size() < 2) {
            return 0.0;
        }
        BigDecimal firstPrice = series.get(0).markPrice();
        BigDecimal lastPrice = series.get(series.size() - 1).markPrice();

        if (firstPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }

        return (lastPrice.doubleValue() / firstPrice.doubleValue() - 1.0) * 100.0;
    }

    private String determineDirection(double baseReturn, double compareReturn, boolean isDiverging) {
        if (!isDiverging) {
            return "NONE";
        }

        if (baseReturn * compareReturn < 0) {
            return "INVERSE";
        }

        if (baseReturn > compareReturn + RETURN_DIFF_THRESHOLD) {
            return "BTC_LEADING";
        }

        if (compareReturn > baseReturn + RETURN_DIFF_THRESHOLD) {
            return "ALT_LEADING";
        }

        return "NONE";
    }

    private DivergenceScore emptyScore(Asset base, Asset compare, long computedAt) {
        return new DivergenceScore(
                base.symbol(),
                compare.symbol(),
                0.0,
                0.0,
                false,
                "NONE",
                computedAt);
    }
}
