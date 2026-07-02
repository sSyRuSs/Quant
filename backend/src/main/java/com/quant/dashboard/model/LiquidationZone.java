package com.quant.dashboard.model;

public record LiquidationZone(
        double price,
        double intensity,
        String side,
        String symbol) {
}
