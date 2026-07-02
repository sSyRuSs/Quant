package com.quant.dashboard.controller;

import com.quant.dashboard.model.AlertRule;
import com.quant.dashboard.model.AlertRuleRequest;
import com.quant.dashboard.service.AlertRuleService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AlertRuleController {
  private final AlertRuleService service;

  public AlertRuleController(AlertRuleService service) {
    this.service = service;
  }

  @GetMapping("/api/alerts/rules")
  List<AlertRule> list() {
    return service.list();
  }

  @PostMapping("/api/alerts/rules")
  AlertRule create(@RequestBody AlertRuleRequest request) {
    return service.create(request);
  }

  @PatchMapping("/api/alerts/rules/{id}")
  AlertRule patch(@PathVariable String id, @RequestBody AlertRuleRequest request) {
    return service.patch(id, request);
  }

  @DeleteMapping("/api/alerts/rules/{id}")
  void delete(@PathVariable String id) {
    service.delete(id);
  }
}
