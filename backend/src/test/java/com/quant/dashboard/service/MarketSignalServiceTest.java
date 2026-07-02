package com.quant.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.AlertOperator;
import com.quant.dashboard.model.AlertRule;
import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.model.SignalSeverity;
import com.quant.dashboard.model.SignalType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MarketSignalServiceTest {
    private final AlertRuleService alertRuleService = mock(AlertRuleService.class);
    private final MarketSignalService service = new MarketSignalService(alertRuleService);

    @Test
    void emitsCriticalFundingSignal() {
        when(alertRuleService.enabledRules()).thenReturn(List.of(rule(
                Asset.BTC,
                SignalType.FUNDING_EXTREME,
                AlertOperator.ABS_ABOVE,
                new BigDecimal("0.0008"),
                SignalSeverity.CRITICAL)));

        List<?> signals = service.evaluate(List.of(metric(
                Asset.BTC,
                new BigDecimal("0.0010"),
                new BigDecimal("1000"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO)));

        assertThat(signals)
                .anySatisfy((signal) -> assertThat(signal)
                        .hasFieldOrPropertyWithValue("type", SignalType.FUNDING_EXTREME)
                        .hasFieldOrPropertyWithValue("severity", SignalSeverity.CRITICAL));
    }

    @Test
    void emitsLiquidationImbalanceSignal() {
        when(alertRuleService.enabledRules()).thenReturn(List.of(rule(
                Asset.ETH,
                SignalType.LIQUIDATION_IMBALANCE,
                AlertOperator.ABOVE,
                new BigDecimal("0.65"),
                SignalSeverity.WARNING)));

        var signals = service.evaluate(List.of(metric(
                Asset.ETH,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new BigDecimal("700"),
                new BigDecimal("300"),
                BigDecimal.ZERO)));

        assertThat(signals)
                .anySatisfy((signal) -> assertThat(signal.type()).isEqualTo(SignalType.LIQUIDATION_IMBALANCE));
    }

    @Test
    void omitsSignalsForQuietMetric() {
        when(alertRuleService.enabledRules()).thenReturn(List.of(rule(
                Asset.SOL,
                SignalType.FUNDING_EXTREME,
                AlertOperator.ABS_ABOVE,
                new BigDecimal("0.0003"),
                SignalSeverity.WARNING)));

        var signals = service.evaluate(List.of(metric(
                Asset.SOL,
                new BigDecimal("0.0001"),
                new BigDecimal("1000"),
                new BigDecimal("50"),
                new BigDecimal("50"),
                new BigDecimal("0.5"))));

        assertThat(signals).isEmpty();
    }

    private AlertRule rule(
            Asset asset,
            SignalType type,
            AlertOperator operator,
            BigDecimal threshold,
            SignalSeverity severity) {
        return new AlertRule(
                "test-rule",
                asset,
                type,
                operator,
                threshold,
                true,
                severity,
                Instant.now());
    }

    private MarketMetric metric(
            Asset asset,
            BigDecimal fundingRate,
            BigDecimal openInterest,
            BigDecimal longLiquidations,
            BigDecimal shortLiquidations,
            BigDecimal volatility) {
        return new MarketMetric(
                asset,
                fundingRate,
                BigDecimal.ZERO,
                openInterest,
                longLiquidations,
                shortLiquidations,
                BigDecimal.ONE,
                50,
                "Neutral",
                volatility,
                BigDecimal.ONE,
                BigDecimal.ZERO,
                Instant.now());
    }
}
