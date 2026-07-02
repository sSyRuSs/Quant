package com.quant.dashboard.service;

import com.quant.dashboard.model.SourceHealth;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class SourceHealthService {
  private final Map<String, SourceHealth> health = new ConcurrentHashMap<>();

  public void markHealthy(String source, String status) {
    health.put(source, new SourceHealth(source, true, status, Instant.now()));
  }

  public void markDegraded(String source, String status) {
    health.put(source, new SourceHealth(source, false, status, Instant.now()));
  }

  public List<SourceHealth> current() {
    return health.values().stream()
        .sorted(Comparator.comparing(SourceHealth::source))
        .toList();
  }

  public List<SourceHealth> currentWithDefaults() {
    List<SourceHealth> current = new ArrayList<>(current());
    ensure(current, "binance-rest");
    ensure(current, "binance-liquidations");
    ensure(current, "fear-greed");
    ensure(current, "redis");
    return current.stream()
        .sorted(Comparator.comparing(SourceHealth::source))
        .toList();
  }

  private void ensure(List<SourceHealth> current, String source) {
    boolean exists = current.stream().anyMatch((item) -> item.source().equals(source));
    if (!exists) {
      current.add(new SourceHealth(source, false, "waiting for first check", Instant.now()));
    }
  }
}
