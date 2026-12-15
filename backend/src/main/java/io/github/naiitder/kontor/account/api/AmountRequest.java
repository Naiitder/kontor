package io.github.naiitder.kontor.account.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;

public record AmountRequest(
        @Schema(description = "Amount in minor units (1 CHF = 100)", example = "50000")
        @Positive long amountMinor) {
}
