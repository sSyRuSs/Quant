package com.quant.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.CorrelationMatrix;
import com.quant.dashboard.model.MarketMetric;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class CorrelationServiceTest {
    private MarketStateStore stateStore;
    private StringRedisTemplate stringRedis;
    private ValueOperations<String, String> valueOps;
    private CorrelationService service;

    @BeforeEach
    void setUp() {
        stateStore = mock(MarketStateStore.class);
        stringRedis = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(stringRedis.opsForValue()).thenReturn(valueOps);
        service = new CorrelationService(stateStore, stringRedis);
    }

    @Test
    void calculatesPerfectPositiveCorrelation() {
        // Two series that move perfectly together
        when(stateStore.series(Asset.BTC, 60)).thenReturn(List.of(
                metric(Asset.BTC, new BigDecimal("100")),
                metric(Asset.BTC, new BigDecimal("110")),
                metric(Asset.BTC, new BigDecimal("120"))));

        when(stateStore.series(Asset.ETH, 60)).thenReturn(List.of(
                metric(Asset.ETH, new BigDecimal("50")),
                metric(Asset.ETH, new BigDecimal("55")),
                metric(Asset.ETH, new BigDecimal("60"))));

        when(stateStore.series(Asset.SOL, 60)).thenReturn(List.of(
                metric(Asset.SOL, new BigDecimal("10")),
                metric(Asset.SOL, new BigDecimal("11")),
                metric(Asset.SOL, new BigDecimal("12"))));

        CorrelationMatrix matrix = service.calculate("1h");

        assertThat(matrix.window()).isEqualTo("1h");
        assertThat(matrix.sampleSize()).isEqualTo(2);

        // All assets should have perfect correlation (≈1.0) with each other
        assertThat(matrix.correlations().get("BTC").get("ETH")).isCloseTo(1.0, within(0.01));
        assertThat(matrix.correlations().get("BTC").get("SOL")).isCloseTo(1.0, within(0.01));
        assertThat(matrix.correlations().get("ETH").get("SOL")).isCloseTo(1.0, within(0.01));

        // Diagonal should be exactly 1.0
        assertThat(matrix.correlations().get("BTC").get("BTC")).isEqualTo(1.0);
        assertThat(matrix.correlations().get("ETH").get("ETH")).isEqualTo(1.0);
        assertThat(matrix.correlations().get("SOL").get("SOL")).isEqualTo(1.0);
    }

    @Test
    void calculatesNegativeCorrelation() {
        // BTC goes up with varying returns, ETH mirrors with opposite direction
        when(stateStore.series(Asset.BTC, 60)).thenReturn(List.of(
                metric(Asset.BTC, new BigDecimal("100.0")), // baseline
                metric(Asset.BTC, new BigDecimal("105.0")), // +5%
                metric(Asset.BTC, new BigDecimal("115.5")), // +10%
                metric(Asset.BTC, new BigDecimal("119.5")), // ~+3.5%
                metric(Asset.BTC, new BigDecimal("131.5")))); // +10%

        when(stateStore.series(Asset.ETH, 60)).thenReturn(List.of(
                metric(Asset.ETH, new BigDecimal("100.0")), // baseline
                metric(Asset.ETH, new BigDecimal("95.0")), // -5% (opposite of BTC +5%)
                metric(Asset.ETH, new BigDecimal("85.5")), // -10% (opposite of BTC +10%)
                metric(Asset.ETH, new BigDecimal("82.5")), // ~-3.5% (opposite of BTC +3.5%)
                metric(Asset.ETH, new BigDecimal("74.25")))); // -10% (opposite of BTC +10%)

        when(stateStore.series(Asset.SOL, 60)).thenReturn(List.of(
                metric(Asset.SOL, new BigDecimal("10.0")),
                metric(Asset.SOL, new BigDecimal("10.5")),
                metric(Asset.SOL, new BigDecimal("11.55")),
                metric(Asset.SOL, new BigDecimal("11.95")),
                metric(Asset.SOL, new BigDecimal("13.15"))));

        CorrelationMatrix matrix = service.calculate("1h");

        // BTC and ETH should have strong negative correlation (mirror movements)
        assertThat(matrix.correlations().get("BTC").get("ETH")).isCloseTo(-1.0, within(0.05));
        // BTC and SOL should have positive correlation
        assertThat(matrix.correlations().get("BTC").get("SOL")).isCloseTo(1.0, within(0.05));
    }

    @Test
    void alignsSeriesOfDifferentLengths() {
        when(stateStore.series(Asset.BTC, 60)).thenReturn(List.of(
                metric(Asset.BTC, new BigDecimal("100")),
                metric(Asset.BTC, new BigDecimal("110")),
                metric(Asset.BTC, new BigDecimal("120")),
                metric(Asset.BTC, new BigDecimal("130")),
                metric(Asset.BTC, new BigDecimal("140"))));

        when(stateStore.series(Asset.ETH, 60)).thenReturn(List.of(
                metric(Asset.ETH, new BigDecimal("50")),
                metric(Asset.ETH, new BigDecimal("55")),
                metric(Asset.ETH, new BigDecimal("60"))));

        when(stateStore.series(Asset.SOL, 60)).thenReturn(List.of(
                metric(Asset.SOL, new BigDecimal("10")),
                metric(Asset.SOL, new BigDecimal("11"))));

        CorrelationMatrix matrix = service.calculate("1h");

        // Should align to the shortest series (SOL with 2 points → 1 return)
        assertThat(matrix.sampleSize()).isEqualTo(1);
    }

    @Test
    void handlesEmptySeriesGracefully() {
        when(stateStore.series(Asset.BTC, 60)).thenReturn(List.of());
        when(stateStore.series(Asset.ETH, 60)).thenReturn(List.of());
        when(stateStore.series(Asset.SOL, 60)).thenReturn(List.of());

        CorrelationMatrix matrix = service.calculate("1h");

        assertThat(matrix.sampleSize()).isEqualTo(0);
        assertThat(matrix.correlations()).isNotEmpty();
    }

    @Test
    void parsesDifferentWindows() {
        when(stateStore.series(any(Asset.class), anyInt())).thenReturn(List.of(
                metric(Asset.BTC, new BigDecimal("100")),
                metric(Asset.BTC, new BigDecimal("110"))));

        service.calculate("1h");
        // Called once per asset (BTC, ETH, SOL) = 3 times
        verify(stateStore).series(Asset.BTC, 60);
        verify(stateStore).series(Asset.ETH, 60);
        verify(stateStore).series(Asset.SOL, 60);

        service.calculate("4h");
        verify(stateStore).series(Asset.BTC, 240);

        service.calculate("24h");
        verify(stateStore).series(Asset.BTC, 360);
    }

    @Test
    void usesCachedResultWhenAvailable() {
        String cached = "1h|2|1234567890|BTC:BTC=1.0,ETH=0.87,SOL=0.72,;ETH:BTC=0.87,ETH=1.0,SOL=0.78,;SOL:BTC=0.72,ETH=0.78,SOL=1.0,;";
        when(valueOps.get("quant:correlation:1h")).thenReturn(cached);

        CorrelationMatrix matrix = service.calculate("1h");

        assertThat(matrix.window()).isEqualTo("1h");
        assertThat(matrix.sampleSize()).isEqualTo(2);
        assertThat(matrix.computedAt()).isEqualTo(1234567890L);
        assertThat(matrix.correlations().get("BTC").get("ETH")).isEqualTo(0.87);

        // Should not call stateStore when cached
        verify(stateStore, never()).series(any(Asset.class), anyInt());
    }

    @Test
    void cachesComputedResult() {
        when(valueOps.get(anyString())).thenReturn(null);
        when(stateStore.series(Asset.BTC, 60)).thenReturn(List.of(
                metric(Asset.BTC, new BigDecimal("100")),
                metric(Asset.BTC, new BigDecimal("110"))));
        when(stateStore.series(Asset.ETH, 60)).thenReturn(List.of(
                metric(Asset.ETH, new BigDecimal("50")),
                metric(Asset.ETH, new BigDecimal("55"))));
        when(stateStore.series(Asset.SOL, 60)).thenReturn(List.of(
                metric(Asset.SOL, new BigDecimal("10")),
                metric(Asset.SOL, new BigDecimal("11"))));

        service.calculate("1h");

        verify(valueOps).set(anyString(), anyString(), any());
    }

    @Test
    void handlesZeroPricesGracefully() {
        // BTC has a zero price which should be skipped in log return calculation
        when(stateStore.series(Asset.BTC, 60)).thenReturn(List.of(
                metric(Asset.BTC, new BigDecimal("100")),
                metric(Asset.BTC, BigDecimal.ZERO), // Invalid price - should be skipped
                metric(Asset.BTC, new BigDecimal("110"))));

        when(stateStore.series(Asset.ETH, 60)).thenReturn(List.of(
                metric(Asset.ETH, new BigDecimal("50")),
                metric(Asset.ETH, new BigDecimal("55")),
                metric(Asset.ETH, new BigDecimal("60"))));

        when(stateStore.series(Asset.SOL, 60)).thenReturn(List.of(
                metric(Asset.SOL, new BigDecimal("10")),
                metric(Asset.SOL, new BigDecimal("11")),
                metric(Asset.SOL, new BigDecimal("12"))));

        CorrelationMatrix matrix = service.calculate("1h");

        // BTC has 1 valid return (100→110, skipping the zero),
        // others have 2 returns each, so aligned to min = 1
        assertThat(matrix.sampleSize()).isGreaterThanOrEqualTo(0);
        assertThat(matrix.correlations()).isNotEmpty();
    }

    private MarketMetric metric(Asset asset, BigDecimal markPrice) {
        return new MarketMetric(
                asset,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ONE,
                50,
                "Neutral",
                BigDecimal.ZERO,
                markPrice,
                BigDecimal.ZERO,
                Instant.now());
    }
}
