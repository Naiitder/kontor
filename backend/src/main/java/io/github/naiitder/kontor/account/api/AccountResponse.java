package io.github.naiitder.kontor.account.api;

import io.github.naiitder.kontor.ledger.Account;

import java.time.Instant;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        String iban,
        String name,
        String currency,
        String status,
        long balanceMinor,
        Instant createdAt
) {
    public static AccountResponse from(Account account){
        return new AccountResponse(
                account.getId(),
                account.getIban(),
                account.getName(),
                account.getCurrency(),
                account.getStatus().name(),
                account.getBalanceMinor(),
                account.getCreatedAt());
    }
}
