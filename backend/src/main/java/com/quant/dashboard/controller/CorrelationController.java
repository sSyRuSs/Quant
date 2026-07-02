package com.quant.dashboard.controller;

import com.quant.dashboard.model.CorrelationMatrix;
import com.quant.dashboard.service.CorrelationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/correlation")
public class CorrelationController {
  private final CorrelationService correlationService;

  public CorrelationController(CorrelationService correlationService) {
    this.correlationService = correlationService;
  }

  @GetMapping
  public CorrelationMatrix getCorrelation(@RequestParam(defaultValue = "1h") String window) {
    return correlationService.calculate(window);
  }
}
