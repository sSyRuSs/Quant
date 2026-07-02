package com.quant.dashboard.service;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.AssetConfig;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class AssetConfigService {
  private static final String KEY_PREFIX = "quant:asset-enabled:";

  private final RedisTemplate<String, Object> redisTemplate;
  private final SourceHealthService healthService;
  private final Map<Asset, Boolean> enabled = new EnumMap<>(Asset.class);

  public AssetConfigService(
      @Qualifier("objectRedisTemplate") RedisTemplate<String, Object> redisTemplate,
      SourceHealthService healthService
  ) {
    this.redisTemplate = redisTemplate;
    this.healthService = healthService;
    for (Asset asset : Asset.values()) {
      enabled.put(asset, true);
    }
    load();
  }

  public List<AssetConfig> all() {
    return Arrays.stream(Asset.values())
        .map((asset) -> AssetConfig.from(asset, isEnabled(asset)))
        .toList();
  }

  public List<Asset> enabledAssets() {
    return Arrays.stream(Asset.values())
        .filter(this::isEnabled)
        .toList();
  }

  public AssetConfig update(Asset asset, boolean nextEnabled) {
    enabled.put(asset, nextEnabled);
    try {
      redisTemplate.opsForValue().set(KEY_PREFIX + asset.name(), nextEnabled);
      healthService.markHealthy("redis", "asset config saved");
    } catch (RuntimeException ignored) {
      healthService.markDegraded("redis", "asset config using memory fallback");
    }
    return AssetConfig.from(asset, nextEnabled);
  }

  public boolean isEnabled(Asset asset) {
    return enabled.getOrDefault(asset, true);
  }

  private void load() {
    for (Asset asset : Asset.values()) {
      try {
        Object value = redisTemplate.opsForValue().get(KEY_PREFIX + asset.name());
        if (value instanceof Boolean bool) {
          enabled.put(asset, bool);
        }
      } catch (RuntimeException ignored) {
        healthService.markDegraded("redis", "asset config using memory fallback");
      }
    }
  }
}
