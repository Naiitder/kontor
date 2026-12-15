package io.github.naiitder.kontor.account;

import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.StatementLine;
import org.springframework.data.domain.Page;

import java.time.Instant;

public record AccountStatement(Account account, Instant from, Instant to, Page<StatementLine> lines) {
}
