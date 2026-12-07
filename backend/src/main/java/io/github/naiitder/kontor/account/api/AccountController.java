package io.github.naiitder.kontor.account.api;


import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.ledger.Account;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService){
        this.accountService = accountService;
    }

    @PostMapping
    public ResponseEntity<AccountResponse> openAccount(@Valid @RequestBody OpenAccountRequest request){
        Account account = accountService.openCustomerAccount(request.name(), request.currency());
        URI location = URI.create("/api/v1/accounts/"+account.getId());
        return ResponseEntity.created(location).body(AccountResponse.from(account));
    }

    @GetMapping("/{accountId}")
    public AccountResponse getAccount(@PathVariable UUID accountId){
        return AccountResponse.from(accountService.getAccount(accountId));
    }

    @PostMapping("/{accountId}/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    public JournalEntryResponse deposit (@PathVariable UUID accountId,
                                         @Valid @RequestBody AmountRequest request){
        return JournalEntryResponse.from(accountService.deposit(accountId, request.amountMinor()));
    }

    @PostMapping("/{accountId}/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    public JournalEntryResponse withdraw(@PathVariable UUID accountId,
                                         @Valid @RequestBody AmountRequest request){
        return JournalEntryResponse.from(accountService.withdraw(accountId, request.amountMinor()));
    }
}
