package io.github.naiitder.kontor.account.api;


import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.account.AccountStatement;
import io.github.naiitder.kontor.ledger.Account;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

@Tag(name = "Accounts", description = "Customer accounts, cash deposits/withdrawals and statements")
@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService){
        this.accountService = accountService;
    }

    @Operation(summary = "Open a customer account")
    @PostMapping
    public ResponseEntity<AccountResponse> openAccount(@Valid @RequestBody OpenAccountRequest request){
        Account account = accountService.openCustomerAccount(request.name(), request.currency());
        URI location = URI.create("/api/v1/accounts/"+account.getId());
        return ResponseEntity.created(location).body(AccountResponse.from(account));
    }

    @Operation(summary = "Get a customer account")
    @GetMapping("/{accountId}")
    public AccountResponse getAccount(@PathVariable UUID accountId){
        return AccountResponse.from(accountService.getAccount(accountId));
    }

    @Operation(summary = "Deposit cash")
    @PostMapping("/{accountId}/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    public JournalEntryResponse deposit (@PathVariable UUID accountId,
                                         @Valid @RequestBody AmountRequest request){
        return JournalEntryResponse.from(accountService.deposit(accountId, request.amountMinor()));
    }

    @Operation(summary = "Withdraw cash")
    @PostMapping("/{accountId}/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    public JournalEntryResponse withdraw(@PathVariable UUID accountId,
                                         @Valid @RequestBody AmountRequest request){
        return JournalEntryResponse.from(accountService.withdraw(accountId, request.amountMinor()));
    }

    @Operation(summary = "Get the account statement")
    @GetMapping("/{accountId}/statement")
    public StatementResponse getStatement(
            @PathVariable UUID accountId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
            ){
        AccountStatement statement = accountService.getStatement(
                accountId,from,to, PageRequest.of(page,size)
        );
        return StatementResponse.from(statement);
    }
}
