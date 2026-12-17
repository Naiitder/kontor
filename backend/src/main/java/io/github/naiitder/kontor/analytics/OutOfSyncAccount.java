package io.github.naiitder.kontor.analytics;

import java.util.UUID;

public record OutOfSyncAccount(
        UUID accountId,
        String name,
        String type,
        String iban,
        String currency,
        long cachedBalanceMinor,
        long ledgerBalanceMinor,
        long differenceMinor
) {
}
