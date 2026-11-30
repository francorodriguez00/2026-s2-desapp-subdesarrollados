package com.furbo.service.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.function.Supplier;

@Component
public class FurboMetrics {

    private final MeterRegistry registry;

    public FurboMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordOrderCreated(String side, String type) {
        runAfterCommitOrNow(() -> {
            Counter.builder("furbo.orders.created")
                .tag("side", side != null ? side : "UNKNOWN")
                .tag("type", type != null ? type : "UNKNOWN")
                .register(registry)
                .increment();
        });
    }

    public void recordTradeExecuted(BigDecimal volume) {
        runAfterCommitOrNow(() -> {
            Counter.builder("furbo.trades.executed")
                .register(registry)
                .increment();

            if (volume != null) {
                DistributionSummary.builder("furbo.trades.volume")
                    .register(registry)
                    .record(volume.doubleValue());
            }
        });
    }

    public void recordQuoteCreated(String strategy) {
        Counter.builder("furbo.quotes.created")
            .tag("strategy", strategy != null ? strategy : "UNKNOWN")
            .register(registry)
            .increment();
    }

    public <T> T recordRecalculation(String trigger, Supplier<T> action) {
        Timer timer = Timer.builder("furbo.quotes.recalculation")
            .tag("trigger", trigger != null ? trigger : "UNKNOWN")
            .register(registry);
        return timer.record(action);
    }

    public void runAfterCommitOrNow(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
