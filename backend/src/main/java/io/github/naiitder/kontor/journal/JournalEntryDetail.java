package io.github.naiitder.kontor.journal;

import io.github.naiitder.kontor.ledger.Direction;
import io.github.naiitder.kontor.ledger.JournalEntryType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JournalEntryDetail(
        UUID id,
        JournalEntryType type,
        String description,
        Instant createdAt,
        boolean balanced,
        List<Line> lines
) {
    public record Line(UUID accountId, String accountName, String iban,
                       Direction direction, long amountMinor) {
    }
}
