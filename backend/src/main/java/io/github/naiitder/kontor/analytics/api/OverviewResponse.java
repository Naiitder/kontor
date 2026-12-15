package io.github.naiitder.kontor.analytics.api;

import io.github.naiitder.kontor.analytics.OverviewMetrics;

public record OverviewResponse(
        long customerAccounts,
        long customerBalanceMinor,
        long cashBalanceMinor,
        boolean ledgerBalanced,
        boolean cashReconciled,
        long accountsOutOfSync
) {
    public static OverviewResponse from(OverviewMetrics metrics){
        return new OverviewResponse(
                metrics.customerAccounts(),
                metrics.customerBalanceMinor(),
                metrics.cashBalanceMinor(),
                metrics.ledgerBalanced(),
                metrics.cashReconciled(),
                metrics.accountsOutOfSync()
        );
    }
}
