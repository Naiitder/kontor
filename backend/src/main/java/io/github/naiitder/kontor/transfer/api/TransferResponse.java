package io.github.naiitder.kontor.transfer.api;

import io.github.naiitder.kontor.transfer.Transfer;

import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
        UUID id,
        UUID fromAccountId,
        UUID toAccountId,
        long amountMinor,
        UUID journalEntryId,
        Instant createdAt
) {
    public static TransferResponse from(Transfer transfer){
        return new TransferResponse(
                transfer.getId(),
                transfer.getFromAccountId(),
                transfer.getToAccountId(),
                transfer.getAmountMinor(),
                transfer.getJournalEntryId(),
                transfer.getCreatedAt()
        );
    }
}
