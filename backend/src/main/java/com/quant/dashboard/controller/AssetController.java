package com.quant.dashboard.controller;

import com.quant.dashboard.model.Asset;
import com.quant.dashboard.model.AssetConfig;
import com.quant.dashboard.model.AssetConfigRequest;
import com.quant.dashboard.service.AssetConfigService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AssetController {
  private final AssetConfigService service;

  public AssetController(AssetConfigService service) {
    this.service = service;
  }

  @GetMapping("/api/assets")
  List<AssetConfig> list() {
    return service.all();
  }

  @PatchMapping("/api/assets/{asset}")
  AssetConfig update(@PathVariable Asset asset, @RequestBody AssetConfigRequest request) {
    return service.update(asset, request.enabled() == null || request.enabled());
  }
}
