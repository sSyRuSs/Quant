package com.quant.dashboard.service;

import com.quant.dashboard.model.AlertRule;
import com.quant.dashboard.model.BacktestEvent;
import com.quant.dashboard.model.BacktestRequest;
import com.quant.dashboard.model.BacktestResult;
import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.model.SignalSeverity;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BacktestService {
  private final MarketStateStore store;
  private final MarketSignalService signalService;

  public BacktestService(MarketStateStore store, MarketSignalService signalService) {
    this.store = store;
    this.signalService = signalService;
  }

  public BacktestResult run(BacktestRequest request) {
    if (request.rule() == null) {
      return new BacktestResult(request.asset(), 0, SignalSeverity.INFO, List.of());
    }
    List<MarketMetric> series = store.series(request.asset(), 360).stream()
        .filter((metric) -> within(metric.updatedAt(), request.from(), request.to()))
        .toList();
    AlertRule rule = signalService.ruleFromRequest(request.asset(), request.rule());
    List<BacktestEvent> events = series.stream()
        .filter((metric) -> signalService.matchesRule(metric, rule, series))
        .map((metric) -> new BacktestEvent(metric.updatedAt(), rule.type(), rule.severity(),
            signalService.valueFor(metric, rule.type(), series), rule.threshold()))
        .toList();
    SignalSeverity maxSeverity = events.stream()
        .map(BacktestEvent::severity)
        .max(MarketSignalService::compareSeverity)
        .orElse(SignalSeverity.INFO);
    return new BacktestResult(request.asset(), events.size(), maxSeverity, events);
  }

  private boolean within(Instant value, Instant from, Instant to) {
    boolean afterFrom = from == null || !value.isBefore(from);
    boolean beforeTo = to == null || !value.isAfter(to);
    return afterFrom && beforeTo;
  }
}
