package io.github.naiitder.kontor.ledger;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(UUID accountId, long balanceMinor, long requestedMinor){
        super("Insufficient funds in account %s: balance=%d requested=%d"
                .formatted(accountId, balanceMinor, requestedMinor));
    }
}