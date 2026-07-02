package com.quant.dashboard.model;

public record AssetConfig(Asset asset, String symbol, boolean enabled) {
  public static AssetConfig from(Asset asset, boolean enabled) {
    return new AssetConfig(asset, asset.symbol(), enabled);
  }
}
