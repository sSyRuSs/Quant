package com.quant.dashboard.controller;

import com.quant.dashboard.model.MarketMetric;
import com.quant.dashboard.service.MetricsExportService;
import java.io.StringWriter;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metrics")
public class MetricsExportController {
    private final MetricsExportService exportService;

    public MetricsExportController(MetricsExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/export")
    public ResponseEntity<Object> exportMetrics(
            @RequestParam String symbol,
            @RequestParam(defaultValue = "json") String format) {
        List<MarketMetric> history;
        try {
            history = exportService.getHistory(symbol.toUpperCase(), 360);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid symbol: " + symbol);
        }

        if ("csv".equalsIgnoreCase(format)) {
            String csv = convertToCsv(history);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv"));
            headers.setContentDispositionFormData("attachment", symbol + "_metrics.csv");
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(csv);
        } else if ("json".equalsIgnoreCase(format)) {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(history);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid format: " + format + ". Supported formats: json, csv");
        }
    }

    private String convertToCsv(List<MarketMetric> metrics) {
        StringWriter writer = new StringWriter();
        writer.append(
                "timestamp,symbol,fundingRate,openInterest,markPrice,liquidationLong,liquidationShort,sentiment,volatility,fundingRateDelta,liquidationImbalanceRatio,basisBps\n");

        for (MarketMetric metric : metrics) {
            writer.append(escapeField(metric.updatedAt().toString()))
                    .append(',')
                    .append(escapeField(metric.asset().symbol()))
                    .append(',')
                    .append(escapeField(metric.fundingRate().toPlainString()))
                    .append(',')
                    .append(escapeField(metric.openInterest().toPlainString()))
                    .append(',')
                    .append(escapeField(metric.markPrice().toPlainString()))
                    .append(',')
                    .append(escapeField(metric.longLiquidationsUsd().toPlainString()))
                    .append(',')
                    .append(escapeField(metric.shortLiquidationsUsd().toPlainString()))
                    .append(',')
                    .append(String.valueOf(metric.fearGreedValue()))
                    .append(',')
                    .append(escapeField(metric.realizedVolatility().toPlainString()))
                    .append(',')
                    .append(escapeField(metric.fundingRateDelta().toPlainString()))
                    .append(',')
                    .append(escapeField(metric.liquidationImbalanceRatio().toPlainString()))
                    .append(',')
                    .append(escapeField(metric.basisBps().toPlainString()))
                    .append('\n');
        }
        return writer.toString();
    }

    private String escapeField(String field) {
        if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }
}
