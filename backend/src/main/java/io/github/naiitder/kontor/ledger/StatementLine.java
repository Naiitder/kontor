package io.github.naiitder.kontor.ledger;

import java.time.Instant;
import java.util.UUID;

public record StatementLine(
        UUID postingId,
        UUID journalEntryId,
        JournalEntryType type,
        String description,
        Direction direction,
        long amountMinor,
        Instant createdAt
) {

    public long signedAmountFor(Direction normalBalance){
        return direction == normalBalance ? amountMinor : -amountMinor;
    }
}
