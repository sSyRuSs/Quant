package com.quant.dashboard.controller;

import com.quant.dashboard.model.BacktestRequest;
import com.quant.dashboard.model.BacktestResult;
import com.quant.dashboard.service.BacktestService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BacktestController {
  private final BacktestService service;

  public BacktestController(BacktestService service) {
    this.service = service;
  }

  @PostMapping("/api/backtest/signals")
  BacktestResult run(@RequestBody BacktestRequest request) {
    return service.run(request);
  }
}
