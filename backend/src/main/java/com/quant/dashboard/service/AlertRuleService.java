package com.quant.dashboard.service;

import com.quant.dashboard.model.AlertOperator;
import com.quant.dashboard.model.AlertRule;
import com.quant.dashboard.model.AlertRuleRequest;
import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.SignalSeverity;
import com.quant.dashboard.model.SignalType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class AlertRuleService {
  private static final String KEY_PREFIX = "quant:alert-rule:";

  private final RedisTemplate<String, Object> redisTemplate;
  private final SourceHealthService healthService;
  private final Map<String, AlertRule> rules = new ConcurrentHashMap<>();

  public AlertRuleService(
      @Qualifier("objectRedisTemplate") RedisTemplate<String, Object> redisTemplate,
      SourceHealthService healthService) {
    this.redisTemplate = redisTemplate;
    this.healthService = healthService;
    seedDefaults();
  }

  public List<AlertRule> list() {
    return rules.values().stream()
        .sorted(Comparator.comparing(AlertRule::asset).thenComparing(AlertRule::type))
        .toList();
  }

  public List<AlertRule> enabledRules() {
    return list().stream().filter(AlertRule::enabled).toList();
  }

  public AlertRule create(AlertRuleRequest request) {
    AlertRule rule = normalize(UUID.randomUUID().toString(), request, null);
    save(rule);
    return rule;
  }

  public AlertRule patch(String id, AlertRuleRequest request) {
    AlertRule existing = rules.get(id);
    if (existing == null) {
      throw new IllegalArgumentException("Alert rule not found: " + id);
    }
    AlertRule updated = normalize(id, request, existing);
    save(updated);
    return updated;
  }

  public void delete(String id) {
    rules.remove(id);
    try {
      redisTemplate.delete(KEY_PREFIX + id);
    } catch (RuntimeException ignored) {
      healthService.markDegraded("redis", "alert rules using memory fallback");
    }
  }

  private AlertRule normalize(String id, AlertRuleRequest request, AlertRule existing) {
    Asset asset = request.asset() != null ? request.asset() : valueOr(existing, AlertRule::asset, Asset.BTC);
    SignalType type = request.type() != null ? request.type()
        : valueOr(existing, AlertRule::type, SignalType.FUNDING_EXTREME);
    AlertOperator operator = request.operator() != null ? request.operator()
        : valueOr(existing, AlertRule::operator, AlertOperator.ABS_ABOVE);
    BigDecimal threshold = request.threshold() != null ? request.threshold()
        : valueOr(existing, AlertRule::threshold, new BigDecimal("0.0003"));
    boolean enabled = request.enabled() != null ? request.enabled() : existing == null || existing.enabled();
    SignalSeverity severity = request.severity() != null ? request.severity()
        : valueOr(existing, AlertRule::severity, SignalSeverity.WARNING);
    return new AlertRule(id, asset, type, operator, threshold, enabled, severity, Instant.now());
  }

  private void save(AlertRule rule) {
    rules.put(rule.id(), rule);
    try {
      redisTemplate.opsForValue().set(KEY_PREFIX + rule.id(), rule);
      healthService.markHealthy("redis", "alert rule saved");
    } catch (RuntimeException ignored) {
      healthService.markDegraded("redis", "alert rules using memory fallback");
    }
  }

  private void seedDefaults() {
    List<AlertRule> defaults = new ArrayList<>();
    for (Asset asset : Asset.values()) {
      defaults.add(new AlertRule("default-" + asset.name() + "-funding-warning", asset, SignalType.FUNDING_EXTREME,
          AlertOperator.ABS_ABOVE, new BigDecimal("0.0003"), true, SignalSeverity.WARNING, Instant.now()));
      defaults.add(new AlertRule("default-" + asset.name() + "-funding-critical", asset, SignalType.FUNDING_EXTREME,
          AlertOperator.ABS_ABOVE, new BigDecimal("0.0008"), true, SignalSeverity.CRITICAL, Instant.now()));
      defaults.add(new AlertRule("default-" + asset.name() + "-funding-acceleration", asset,
          SignalType.FUNDING_RATE_ACCELERATION,
          AlertOperator.ABS_ABOVE, new BigDecimal("0.0001"), true, SignalSeverity.WARNING, Instant.now()));
      defaults.add(new AlertRule("default-" + asset.name() + "-liquidation", asset, SignalType.LIQUIDATION_IMBALANCE,
          AlertOperator.ABOVE, new BigDecimal("0.65"), true, SignalSeverity.WARNING, Instant.now()));
      defaults
          .add(new AlertRule("default-" + asset.name() + "-cascade-risk", asset, SignalType.LIQUIDATION_CASCADE_RISK,
              AlertOperator.ABOVE, new BigDecimal("5.0"), true, SignalSeverity.WARNING, Instant.now()));
      defaults.add(new AlertRule("default-" + asset.name() + "-basis-extreme", asset, SignalType.BASIS_EXTREME,
          AlertOperator.ABS_ABOVE, new BigDecimal("50"), true, SignalSeverity.WARNING, Instant.now()));
    }
    defaults.forEach((rule) -> rules.putIfAbsent(rule.id(), rule));
  }

  private interface Getter<T> {
    T get(AlertRule rule);
  }

  private <T> T valueOr(AlertRule existing, Getter<T> getter, T fallback) {
    return existing == null ? fallback : getter.get(existing);
  }
}
