package io.github.naiitder.kontor.journal;

import io.github.naiitder.kontor.ledger.JournalEntryType;

import java.time.Instant;
import java.util.UUID;

public record JournalEntryFilter(JournalEntryType type, Instant from, Instant to, UUID accountId) {
}
