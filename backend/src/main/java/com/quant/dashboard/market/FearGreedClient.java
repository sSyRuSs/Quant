package com.quant.dashboard.market;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class FearGreedClient {
  private final WebClient webClient;

  public FearGreedClient(WebClient webClient) {
    this.webClient = webClient;
  }

  public FearGreedValue latest() {
    Map<?, ?> response = webClient.get()
        .uri("https://api.alternative.me/fng/?limit=1")
        .retrieve()
        .bodyToMono(Map.class)
        .timeout(Duration.ofSeconds(3))
        .onErrorReturn(Map.of())
        .block();

    if (response == null || !(response.get("data") instanceof List<?> data) || data.isEmpty()) {
      return new FearGreedValue(50, "Neutral");
    }
    Object first = data.get(0);
    if (!(first instanceof Map<?, ?> row)) {
      return new FearGreedValue(50, "Neutral");
    }
    return new FearGreedValue(parseInt(row.get("value"), 50), String.valueOf(row.get("value_classification")));
  }

  private int parseInt(Object value, int fallback) {
    try {
      return Integer.parseInt(String.valueOf(value));
    } catch (RuntimeException ex) {
      return fallback;
    }
  }

  public record FearGreedValue(int value, String classification) {
  }
}
