package com.quant.dashboard.controller;

import com.quant.dashboard.model.DivergenceScore;
import com.quant.dashboard.service.DivergenceScannerService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/divergence")
public class DivergenceController {
    private final DivergenceScannerService divergenceScannerService;

    public DivergenceController(DivergenceScannerService divergenceScannerService) {
        this.divergenceScannerService = divergenceScannerService;
    }

    @GetMapping
    public List<DivergenceScore> current() {
        return divergenceScannerService.scan();
    }

    @GetMapping("/history")
    public List<List<DivergenceScore>> history(@RequestParam(defaultValue = "20") int limit) {
        return divergenceScannerService.history(limit);
    }
}
