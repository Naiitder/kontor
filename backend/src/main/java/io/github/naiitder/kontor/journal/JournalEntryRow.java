package io.github.naiitder.kontor.journal;

import io.github.naiitder.kontor.ledger.JournalEntryType;

import java.time.Instant;
import java.util.UUID;

public record JournalEntryRow(
        UUID id,
        JournalEntryType type,
        String description,
        Instant createdAt,
        String currency,
        long amountMinor,
        String debitAccounts,
        String creditAccounts
) {
}
