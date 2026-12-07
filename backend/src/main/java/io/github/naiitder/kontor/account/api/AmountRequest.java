package io.github.naiitder.kontor.account.api;

import jakarta.validation.constraints.Positive;

public record AmountRequest(@Positive long amountMinor) {
}
