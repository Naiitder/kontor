package io.github.naiitder.kontor.transfer.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record TransferRequest (
        @Schema(description = "Account to debit") @NotNull UUID fromAccountId,
        @Schema(description = "Account to credit") @NotNull UUID toAccountId,
        @Schema(description = "Amount in minor units (1 CHF = 100)", example = "10000")
        @Positive long amountMinor
){

}
