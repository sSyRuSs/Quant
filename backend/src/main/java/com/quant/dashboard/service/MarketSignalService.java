package com.quant.dashboard.service;

import com.quant.dashboard.model.AlertOperator;
import com.quant.dashboard.model.AlertRule;
import com.quant.dashboard.model.AlertRuleRequest;
import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.model.MarketSignal;
import com.quant.dashboard.model.SignalSeverity;
import com.quant.dashboard.model.SignalType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class MarketSignalService {
  private static final BigDecimal VOLATILITY_WARNING = new BigDecimal("2.5");
  private static final BigDecimal OI_WARNING = new BigDecimal("100000");
  private static final int HISTORY_WINDOW_SECONDS = 300;

  private final AlertRuleService alertRuleService;

  public MarketSignalService(AlertRuleService alertRuleService) {
    this.alertRuleService = alertRuleService;
  }

  public List<MarketSignal> evaluate(List<MarketMetric> metrics) {
    Map<Asset, List<MarketMetric>> emptySeries = new EnumMap<>(Asset.class);
    return evaluate(metrics, emptySeries);
  }

  public List<MarketSignal> evaluate(List<MarketMetric> metrics, Map<Asset, List<MarketMetric>> seriesByAsset) {
    List<MarketSignal> signals = new ArrayList<>();
    List<AlertRule> rules = alertRuleService.enabledRules();
    for (MarketMetric metric : metrics) {
      List<MarketMetric> series = seriesByAsset.getOrDefault(metric.asset(), List.of());
      for (AlertRule rule : rules) {
        if (rule.asset() == metric.asset() && matchesRule(metric, rule, series)) {
          signals.add(signal(metric, rule, series));
        }
      }
      defaultInfoSignals(metric, signals);
    }
    return signals.stream()
        .sorted(Comparator
            .comparingInt((MarketSignal signal) -> severityRank(signal)).reversed()
            .thenComparing((signal) -> signal.asset().name())
            .thenComparing((signal) -> signal.type().name()))
        .toList();
  }

  public AlertRule ruleFromRequest(Asset asset, AlertRuleRequest request) {
    return new AlertRule(
        "backtest-rule",
        asset,
        request.type() == null ? SignalType.FUNDING_EXTREME : request.type(),
        request.operator() == null ? AlertOperator.ABS_ABOVE : request.operator(),
        request.threshold() == null ? new BigDecimal("0.0003") : request.threshold(),
        request.enabled() == null || request.enabled(),
        request.severity() == null ? SignalSeverity.WARNING : request.severity(),
        Instant.now());
  }

  public boolean matchesRule(MarketMetric metric, AlertRule rule, List<MarketMetric> series) {
    BigDecimal value = valueFor(metric, rule.type(), series);
    if (value == null) {
      return false;
    }
    return switch (rule.operator()) {
      case ABOVE -> value.compareTo(rule.threshold()) >= 0;
      case BELOW -> value.compareTo(rule.threshold()) <= 0;
      case ABS_ABOVE -> value.abs().compareTo(rule.threshold()) >= 0;
    };
  }

  public BigDecimal valueFor(MarketMetric metric, SignalType type, List<MarketMetric> series) {
    return switch (type) {
      case FUNDING_EXTREME -> metric.fundingRate();
      case FUNDING_CHANGE -> series.size() < 2 ? null : change(metric.fundingRate(), first(series).fundingRate());
      case FUNDING_RATE_ACCELERATION -> metric.fundingRateDelta();
      case LIQUIDATION_IMBALANCE -> liquidationImbalance(metric);
      case LIQUIDATION_SPIKE -> liquidationSpike(metric, series);
      case LIQUIDATION_CASCADE_RISK -> metric.liquidationImbalanceRatio();
      case VOLATILITY_EXPANSION -> metric.realizedVolatility();
      case OPEN_INTEREST_EXPANSION -> metric.openInterest();
      case OPEN_INTEREST_CHANGE ->
        series.size() < 2 ? null : percentChange(metric.openInterest(), first(series).openInterest());
      case BASIS_EXTREME -> metric.basisBps();
      case PRICE_DIVERGENCE -> null;
    };
  }

  public static int compareSeverity(SignalSeverity left, SignalSeverity right) {
    return Integer.compare(severityRank(left), severityRank(right));
  }

  private MarketSignal signal(MarketMetric metric, AlertRule rule, List<MarketMetric> series) {
    return new MarketSignal(
        metric.asset(),
        rule.type(),
        rule.severity(),
        message(rule),
        valueFor(metric, rule.type(), series),
        rule.threshold(),
        baselineFor(rule.type(), series),
        HISTORY_WINDOW_SECONDS,
        Instant.now());
  }

  private void defaultInfoSignals(MarketMetric metric, List<MarketSignal> signals) {
    if (metric.realizedVolatility().compareTo(VOLATILITY_WARNING) >= 0) {
      signals.add(new MarketSignal(metric.asset(), SignalType.VOLATILITY_EXPANSION, SignalSeverity.INFO,
          "Realized volatility is elevated", metric.realizedVolatility(), VOLATILITY_WARNING, Instant.now()));
    }
    if (metric.openInterest().compareTo(OI_WARNING) >= 0) {
      signals.add(new MarketSignal(metric.asset(), SignalType.OPEN_INTEREST_EXPANSION, SignalSeverity.INFO,
          "Open interest is large enough to monitor closely", metric.openInterest(), OI_WARNING, Instant.now()));
    }
  }

  private String message(AlertRule rule) {
    return switch (rule.type()) {
      case FUNDING_EXTREME -> "Funding crossed configured threshold";
      case FUNDING_CHANGE -> "Funding changed sharply over the recent window";
      case FUNDING_RATE_ACCELERATION -> "Funding rate accelerating beyond threshold";
      case LIQUIDATION_IMBALANCE -> "Liquidations are skewed to one side";
      case LIQUIDATION_SPIKE -> "Liquidation pressure spiked over recent baseline";
      case LIQUIDATION_CASCADE_RISK -> "Extreme liquidation imbalance indicates cascade risk";
      case VOLATILITY_EXPANSION -> "Realized volatility crossed configured threshold";
      case OPEN_INTEREST_EXPANSION -> "Open interest crossed configured threshold";
      case OPEN_INTEREST_CHANGE -> "Open interest changed sharply over the recent window";
      case BASIS_EXTREME -> "Mark-to-index basis crossed configured threshold";
      case PRICE_DIVERGENCE -> "Price divergence detected between assets";
    };
  }

  private BigDecimal baselineFor(SignalType type, List<MarketMetric> series) {
    if (series.size() < 2) {
      return null;
    }
    return switch (type) {
      case FUNDING_CHANGE -> first(series).fundingRate();
      case LIQUIDATION_SPIKE -> averageLiquidations(series);
      case OPEN_INTEREST_CHANGE -> first(series).openInterest();
      default -> null;
    };
  }

  private BigDecimal liquidationImbalance(MarketMetric metric) {
    BigDecimal total = metric.longLiquidationsUsd().add(metric.shortLiquidationsUsd());
    if (total.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    BigDecimal longShare = metric.longLiquidationsUsd().divide(total, 4, RoundingMode.HALF_UP);
    BigDecimal shortShare = metric.shortLiquidationsUsd().divide(total, 4, RoundingMode.HALF_UP);
    return longShare.max(shortShare);
  }

  private BigDecimal liquidationSpike(MarketMetric metric, List<MarketMetric> series) {
    BigDecimal baseline = averageLiquidations(series);
    if (baseline == null || baseline.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }
    BigDecimal current = metric.longLiquidationsUsd().add(metric.shortLiquidationsUsd());
    return current.divide(baseline, 4, RoundingMode.HALF_UP);
  }

  private BigDecimal averageLiquidations(List<MarketMetric> series) {
    if (series.size() < 2) {
      return null;
    }
    BigDecimal total = BigDecimal.ZERO;
    int count = 0;
    for (MarketMetric metric : series) {
      total = total.add(metric.longLiquidationsUsd()).add(metric.shortLiquidationsUsd());
      count++;
    }
    return count == 0 ? null : total.divide(BigDecimal.valueOf(count), 4, RoundingMode.HALF_UP);
  }

  private BigDecimal change(BigDecimal current, BigDecimal baseline) {
    return current.subtract(baseline);
  }

  private BigDecimal percentChange(BigDecimal current, BigDecimal baseline) {
    if (baseline.compareTo(BigDecimal.ZERO) == 0) {
      return null;
    }
    return current.subtract(baseline).divide(baseline, 6, RoundingMode.HALF_UP);
  }

  private MarketMetric first(List<MarketMetric> series) {
    return series.isEmpty() ? MarketMetric.seed(Asset.BTC) : series.get(0);
  }

  private static int severityRank(MarketSignal signal) {
    return severityRank(signal.severity());
  }

  private static int severityRank(SignalSeverity severity) {
    return switch (severity) {
      case CRITICAL -> 3;
      case WARNING -> 2;
      case INFO -> 1;
    };
  }
}
