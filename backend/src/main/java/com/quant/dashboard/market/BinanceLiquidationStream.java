package com.quant.dashboard.market;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.LiquidationSide;
import com.quant.dashboard.service.MarketStateStore;
import com.quant.dashboard.service.SourceHealthService;
import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.Locale;
import java.util.concurrent.CompletionStage;
import org.springframework.stereotype.Component;

@Component
public class BinanceLiquidationStream implements WebSocket.Listener {
  private static final URI STREAM_URI = URI.create(
      "wss://fstream.binance.com/stream?streams=btcusdt@forceOrder/ethusdt@forceOrder/solusdt@forceOrder"
  );

  private final ObjectMapper objectMapper;
  private final MarketStateStore store;
  private final SourceHealthService healthService;

  public BinanceLiquidationStream(ObjectMapper objectMapper, MarketStateStore store, SourceHealthService healthService) {
    this.objectMapper = objectMapper;
    this.store = store;
    this.healthService = healthService;
  }

  @PostConstruct
  void connect() {
    HttpClient.newHttpClient().newWebSocketBuilder().buildAsync(STREAM_URI, this)
        .exceptionally((ex) -> {
          healthService.markDegraded("binance-liquidations", "stream connection failed");
          return null;
        });
  }

  @Override
  public void onOpen(WebSocket webSocket) {
    healthService.markHealthy("binance-liquidations", "stream connected");
    webSocket.request(1);
  }

  @Override
  public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
    webSocket.request(1);
    try {
      JsonNode order = objectMapper.readTree(data.toString()).path("data").path("o");
      Asset asset = Asset.fromSymbol(order.path("s").asText());
      LiquidationSide side = "SELL".equals(order.path("S").asText().toUpperCase(Locale.ROOT))
          ? LiquidationSide.LONG
          : LiquidationSide.SHORT;
      BigDecimal quantity = new BigDecimal(order.path("z").asText("0"));
      BigDecimal averagePrice = new BigDecimal(order.path("ap").asText("0"));
      store.addLiquidation(asset, side, quantity.multiply(averagePrice));
      healthService.markHealthy("binance-liquidations", "latest liquidation frame received");
    } catch (Exception ignored) {
      healthService.markDegraded("binance-liquidations", "ignored malformed stream frame");
      // Bad frames should not break the stream listener.
    }
    return null;
  }
}
