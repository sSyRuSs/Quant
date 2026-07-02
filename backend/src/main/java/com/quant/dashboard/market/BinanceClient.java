package com.quant.dashboard.market;

import com.quant.dashboard.model.Asset;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class BinanceClient {
  private static final String BASE_URL = "https://fapi.binance.com";
  private final WebClient webClient;

  public BinanceClient(WebClient webClient) {
    this.webClient = webClient;
  }

  public BigDecimal latestFundingRate(Asset asset) {
    List<?> response = webClient.get()
        .uri(BASE_URL + "/fapi/v1/fundingRate?symbol={symbol}&limit=1", asset.symbol())
        .retrieve()
        .bodyToMono(List.class)
        .timeout(Duration.ofSeconds(3))
        .onErrorReturn(List.of())
        .block();

    if (response == null || response.isEmpty() || !(response.get(0) instanceof Map<?, ?> row)) {
      return BigDecimal.ZERO;
    }
    return decimal(row.get("fundingRate"));
  }

  public BigDecimal openInterest(Asset asset) {
    Map<?, ?> response = webClient.get()
        .uri(BASE_URL + "/fapi/v1/openInterest?symbol={symbol}", asset.symbol())
        .retrieve()
        .bodyToMono(Map.class)
        .timeout(Duration.ofSeconds(3))
        .onErrorReturn(Map.of())
        .block();

    return decimal(response == null ? null : response.get("openInterest"));
  }

  public BigDecimal markPrice(Asset asset) {
    Map<?, ?> response = webClient.get()
        .uri(BASE_URL + "/fapi/v1/premiumIndex?symbol={symbol}", asset.symbol())
        .retrieve()
        .bodyToMono(Map.class)
        .timeout(Duration.ofSeconds(3))
        .onErrorReturn(Map.of())
        .block();

    return decimal(response == null ? null : response.get("markPrice"));
  }

  public Map<Asset, BigDecimal> fetchIndexPrices() {
    List<?> response = webClient.get()
        .uri(BASE_URL + "/fapi/v1/premiumIndex")
        .retrieve()
        .bodyToMono(List.class)
        .timeout(Duration.ofSeconds(3))
        .onErrorReturn(List.of())
        .block();

    Map<Asset, BigDecimal> indexPrices = new java.util.EnumMap<>(Asset.class);
    if (response != null) {
      for (Object item : response) {
        if (item instanceof Map<?, ?> row) {
          String symbol = (String) row.get("symbol");
          BigDecimal indexPrice = decimal(row.get("indexPrice"));
          for (Asset asset : Asset.values()) {
            if (asset.symbol().equals(symbol)) {
              indexPrices.put(asset, indexPrice);
              break;
            }
          }
        }
      }
    }
    return indexPrices;
  }

  private BigDecimal decimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    try {
      return new BigDecimal(value.toString());
    } catch (NumberFormatException ex) {
      return BigDecimal.ZERO;
    }
  }
}
