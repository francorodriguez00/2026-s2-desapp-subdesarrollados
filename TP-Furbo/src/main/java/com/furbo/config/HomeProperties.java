package com.furbo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "furbo.home")
public record HomeProperties(
    Integer topSize,
    Trends trends,
    Market market
) {
    public record Trends(Integer referenceDays) {}
    public record Market(BigDecimal discountThresholdPercent, Integer periodDays) {}

    public HomeProperties {
        if (topSize == null || topSize <= 0) topSize = 5;
        if (trends == null || trends.referenceDays() == null || trends.referenceDays() <= 0) {
            trends = new Trends(7);
        }
        if (market == null) {
            market = new Market(BigDecimal.valueOf(5), 7);
        } else {
            if (market.discountThresholdPercent() == null) {
                market = new Market(BigDecimal.valueOf(5), market.periodDays() != null ? market.periodDays() : 7);
            }
            if (market.periodDays() == null || market.periodDays() <= 0) {
                market = new Market(market.discountThresholdPercent(), 7);
            }
        }
    }
}
