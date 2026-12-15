package io.github.naiitder.kontor.account.api;

import io.github.naiitder.kontor.account.AccountStatement;
import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.StatementLine;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StatementResponse(
        UUID accountId,
        String iban,
        String currency,
        Instant from,
        Instant to,
        List<Line> lines,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public record Line(
      UUID postingId,
      UUID journalEntryId,
      String type,
      String description,
      String direction,
      long amountMinor,
      long signedAmountMinor,
      Instant createdAt
    ){}

    public static StatementResponse from(AccountStatement statement){
        Account account = statement.account();
        Page<StatementLine> page = statement.lines();

        List<Line> lines = page.getContent().stream()
                .map(line -> new Line(
                        line.postingId(),
                        line.journalEntryId(),
                        line.type().name(),
                        line.description(),
                        line.direction().name(),
                        line.amountMinor(),
                        line.signedAmountFor(account.getNormalBalance()),
                        line.createdAt()))
                .toList();

        return new StatementResponse(
                account.getId(), account.getIban(), account.getCurrency(),
                statement.from(), statement.to(),
                lines,
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages()
        );
    }
}
