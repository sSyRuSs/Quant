package com.quant.dashboard.controller;

import com.quant.dashboard.model.RegimeSnapshot;
import com.quant.dashboard.service.MarketRegimeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/regime")
public class RegimeController {
    private final MarketRegimeService regimeService;

    public RegimeController(MarketRegimeService regimeService) {
        this.regimeService = regimeService;
    }

    @GetMapping
    public RegimeSnapshot current() {
        return regimeService.getCurrent();
    }
}
