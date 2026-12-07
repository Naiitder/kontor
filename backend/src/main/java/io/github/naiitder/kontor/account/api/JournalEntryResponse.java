package io.github.naiitder.kontor.account.api;

import io.github.naiitder.kontor.ledger.JournalEntry;
import io.github.naiitder.kontor.ledger.JournalEntryRepository;
import io.github.naiitder.kontor.ledger.Posting;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JournalEntryResponse(
        UUID id,
        String type,
        String description,
        Instant createdAt,
        List<PostingResponse> postings
) {
    public record PostingResponse(UUID accountId, String direction, long amountMinor){
        static PostingResponse from (Posting posting){
            return new PostingResponse(
                    posting.getAccount().getId(),
                    posting.getDirection().name(),
                    posting.getAmountMinor()
            );
        }
    }

    public static JournalEntryResponse from (JournalEntry entry){
        return new JournalEntryResponse(
                entry.getId(),
                entry.getType().name(),
                entry.getDescription(),
                entry.getCreatedAt(),
                entry.getPostings().stream().map(PostingResponse::from).toList()
        );
    }
}
