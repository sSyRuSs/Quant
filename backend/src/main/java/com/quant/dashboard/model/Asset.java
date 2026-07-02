package com.quant.dashboard.model;

public enum Asset {
  BTC("BTCUSDT"),
  ETH("ETHUSDT"),
  SOL("SOLUSDT");

  private final String symbol;

  Asset(String symbol) {
    this.symbol = symbol;
  }

  public String symbol() {
    return symbol;
  }

  public static Asset fromSymbol(String symbol) {
    for (Asset asset : values()) {
      if (asset.symbol.equalsIgnoreCase(symbol)) {
        return asset;
      }
    }
    throw new IllegalArgumentException("Unsupported symbol: " + symbol);
  }
}
