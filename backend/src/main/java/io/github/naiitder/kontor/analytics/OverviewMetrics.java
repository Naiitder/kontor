package io.github.naiitder.kontor.analytics;

public record OverviewMetrics(
        long customerAccounts,
        long customerBalanceMinor,
        long cashBalanceMinor,
        long totalDebitsMinor,
        long totalCreditsMinor,
        long accountsOutOfSync
) {

    public boolean ledgerBalanced(){
        return totalDebitsMinor == totalCreditsMinor;
    }

    public boolean cashReconciled(){
        return customerBalanceMinor == cashBalanceMinor;
    }
}
