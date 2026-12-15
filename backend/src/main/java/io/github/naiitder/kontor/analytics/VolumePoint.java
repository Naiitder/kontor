package io.github.naiitder.kontor.analytics;

import io.github.naiitder.kontor.ledger.JournalEntryType;

import java.time.LocalDate;

public record VolumePoint(LocalDate bucket, JournalEntryType type, long operations, long volumeMinor) {
}
